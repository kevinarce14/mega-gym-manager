package com.megagym.report;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.daypass.DayPass;
import com.megagym.daypass.DayPassRepository;
import com.megagym.daypass.DayPassResponse;
import com.megagym.drink.DrinkSale;
import com.megagym.drink.DrinkSaleRepository;
import com.megagym.drink.DrinkSaleResponse;
import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberBillingService;
import com.megagym.fee.MemberStatus;
import com.megagym.fee.Payment;
import com.megagym.fee.PaymentMethodTotal;
import com.megagym.fee.PaymentRepository;
import com.megagym.member.Member;
import com.megagym.member.MemberDeactivation;
import com.megagym.member.MemberDeactivationRepository;
import com.megagym.member.MemberRepository;
import com.megagym.member.MemberSummary;
import com.megagym.price.PaymentMethod;
import com.megagym.report.CashReport.DayPasses;
import com.megagym.report.CashReport.DrinkSales;
import com.megagym.report.CashReport.DrinkTotal;
import com.megagym.report.CashReport.MethodTotal;
import com.megagym.report.CashReport.Payer;
import com.megagym.report.DebtorsReport.Debtor;
import com.megagym.report.MembersMovementReport.Movement;

/** Reportes del gimnasio (sección 5.6 de CLAUDE.md). En todos, un mes null es el actual. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final PaymentRepository paymentRepository;
    private final DayPassRepository dayPassRepository;
    private final DrinkSaleRepository drinkSaleRepository;
    private final MemberRepository memberRepository;
    private final MemberDeactivationRepository deactivationRepository;
    private final MemberBillingService billingService;
    private final Clock clock;

    public ReportService(PaymentRepository paymentRepository, DayPassRepository dayPassRepository,
            DrinkSaleRepository drinkSaleRepository, MemberRepository memberRepository, MemberDeactivationRepository deactivationRepository,
            MemberBillingService billingService, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.dayPassRepository = dayPassRepository;
        this.drinkSaleRepository = drinkSaleRepository;
        this.memberRepository = memberRepository;
        this.deactivationRepository = deactivationRepository;
        this.billingService = billingService;
        this.clock = clock;
    }

    public CashReport cash(YearMonth requested) {
        YearMonth month = orCurrent(requested);
        List<DayPass> dayPasses = dayPassRepository
                .findByVoidedFalseAndPaidAtBetweenOrderByPaidAtAscIdAsc(month.atDay(1), month.atEndOfMonth());
        List<DrinkSale> drinkSales = drinkSaleRepository
                .findByVoidedFalseAndSoldAtBetweenOrderBySoldAtDescIdDesc(month.atDay(1), month.atEndOfMonth());
        // Cada pago por día y cada venta entra como un total de un solo pago, y se suma al de las cuotas del mismo medio.
        Map<PaymentMethod, PaymentMethodTotal> totals = Stream.of(
                        paymentRepository.totalsByMethod(month.atDay(1), month.atEndOfMonth()).stream(),
                        dayPasses.stream().map(pass -> new PaymentMethodTotal(pass.getPaymentMethod(), pass.getAmount(), 1)),
                        drinkSales.stream().map(sale -> new PaymentMethodTotal(sale.getPaymentMethod(), sale.getAmount(), 1)))
                .flatMap(Function.identity())
                .collect(Collectors.toMap(PaymentMethodTotal::paymentMethod, Function.identity(), PaymentMethodTotal::plus));

        List<MethodTotal> byMethod = Arrays.stream(PaymentMethod.values())
                .map(method -> totals.getOrDefault(method, new PaymentMethodTotal(method, BigDecimal.ZERO, 0)))
                .map(row -> new MethodTotal(row.paymentMethod(), row.paymentMethod().label(), row.total(), row.payments()))
                .toList();

        return new CashReport(month,
                byMethod.stream().map(MethodTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                byMethod.stream().mapToLong(MethodTotal::payments).sum(),
                byMethod,
                payers(month),
                new DayPasses(
                        dayPasses.stream().map(DayPass::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                        dayPasses.stream().map(DayPassResponse::from).toList()),
                drinks(drinkSales));
    }

    private static DrinkSales drinks(List<DrinkSale> sales) {
        List<DrinkTotal> byDrink = sales.stream()
                .collect(Collectors.toMap(DrinkSale::getDrinkName,
                        sale -> new DrinkTotal(sale.getDrinkName(), sale.getQuantity(), sale.getAmount()),
                        DrinkTotal::plus))
                .values().stream()
                .sorted(Comparator.comparing(DrinkTotal::units).reversed().thenComparing(DrinkTotal::drinkName))
                .toList();
        return new DrinkSales(
                byDrink.stream().map(DrinkTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                byDrink.stream().mapToInt(DrinkTotal::units).sum(),
                byDrink,
                sales.stream().map(DrinkSaleResponse::from).toList());
    }

    /** Un socio que pagó en varias partes (o varios meses juntos) ocupa una sola fila, con la suma. */
    private List<Payer> payers(YearMonth month) {
        // LinkedHashMap conserva el orden en que se agregan: el del primer pago de cada socio.
        Map<Long, List<Payment>> byMember = paymentRepository
                .findValidBetween(month.atDay(1), month.atEndOfMonth()).stream()
                .collect(Collectors.groupingBy(payment -> payment.getFee().getMember().getId(),
                        LinkedHashMap::new, Collectors.toList()));
        List<Member> members = byMember.values().stream()
                .map(payments -> payments.getFirst().getFee().getMember())
                .toList();
        Map<Long, MemberBilling> billings = billingService.of(members);

        return members.stream()
                .map(member -> payer(member, byMember.get(member.getId()), month, billings.get(member.getId())))
                .toList();
    }

    /**
     * Vencidos o con deuda, primero los más atrasados. Los inactivos entran solo si deben:
     * el resto dejó de venir y no hay nada para cobrarles.
     */
    public DebtorsReport debtors() {
        List<Member> members = memberRepository.findByActiveTrue();
        Map<Long, MemberBilling> billings = billingService.of(members);
        LocalDate today = LocalDate.now(clock);

        List<Debtor> debtors = members.stream()
                .map(member -> MemberSummary.from(member, billings.get(member.getId())))
                .filter(member -> member.billing().status() == MemberStatus.OVERDUE || member.billing().hasDebt())
                .map(member -> new Debtor(member, daysOverdue(member.billing().dueDate(), today)))
                .sorted(Comparator
                        .comparing(Debtor::daysOverdue, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Debtor::member, MemberSummary.byName()))
                .toList();

        BigDecimal totalBalance = debtors.stream()
                .map(debtor -> debtor.member().billing().balance())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DebtorsReport(totalBalance, debtors);
    }

    public MembersMovementReport membersMovement(YearMonth requested) {
        YearMonth month = orCurrent(requested);
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();

        // Incluye a los que después se dieron de baja: ese mes fueron un alta igual.
        List<Member> joined = memberRepository.findByJoinedAtBetween(from, to);
        List<MemberDeactivation> returned = deactivationRepository.findReactivatedBetween(from, to);
        List<MemberDeactivation> left = deactivationRepository.findDeactivatedBetween(from, to);
        Set<Long> neverPaid = neverPaid(Stream.concat(joined.stream(),
                Stream.concat(returned.stream(), left.stream()).map(MemberDeactivation::getMember)));

        return new MembersMovementReport(month,
                byDate(joined, Function.identity(), Member::getJoinedAt, neverPaid),
                byDate(returned, MemberDeactivation::getMember, MemberDeactivation::getReactivatedOn, neverPaid),
                byDate(left, MemberDeactivation::getMember, MemberDeactivation::getDeactivatedOn, neverPaid));
    }

    /** Los ids de quienes no tienen ninguna cuota válida. */
    private Set<Long> neverPaid(Stream<Member> members) {
        // distinct: el mismo socio puede ser alta, baja y reactivación en un mismo mes.
        return billingService.of(members.distinct().toList()).entrySet().stream()
                .filter(entry -> entry.getValue().dueDate() == null)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    // ----------------------------------------------------------------- auxiliares

    private YearMonth orCurrent(YearMonth month) {
        return month != null ? month : YearMonth.now(clock);
    }

    private static Payer payer(Member member, List<Payment> payments, YearMonth month, MemberBilling billing) {
        return new Payer(member.getId(), member.getFirstName(), member.getLastName(), member.isActive(),
                payments.getFirst().getPaidAt(),
                payments.stream().map(payment -> payment.getPaymentMethod().label()).distinct().toList(),
                payments.stream().map(Payment::registeredBy).filter(Objects::nonNull).distinct().toList(),
                payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                YearMonth.from(member.getJoinedAt()).equals(month),
                billing.hasDebt());
    }

    private static Long daysOverdue(LocalDate dueDate, LocalDate today) {
        return dueDate == null ? null : Math.max(0, ChronoUnit.DAYS.between(dueDate, today));
    }

    private static <T> List<Movement> byDate(List<T> rows, Function<T, Member> member, Function<T, LocalDate> date,
            Set<Long> neverPaid) {
        return rows.stream()
                .map(row -> Movement.of(member.apply(row), date.apply(row), neverPaid.contains(member.apply(row).getId())))
                .sorted(Comparator.comparing(Movement::date).thenComparing(Movement::memberId))
                .toList();
    }
}
