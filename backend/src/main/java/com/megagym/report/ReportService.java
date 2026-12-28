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
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
import com.megagym.report.CashReport.MethodTotal;
import com.megagym.report.CashReport.Payer;
import com.megagym.report.DebtorsReport.Debtor;
import com.megagym.report.MembersMovementReport.Movement;

/** Reportes del gimnasio (sección 5.6 de CLAUDE.md). En todos, un mes null es el actual. */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final PaymentRepository paymentRepository;
    private final MemberRepository memberRepository;
    private final MemberDeactivationRepository deactivationRepository;
    private final MemberBillingService billingService;
    private final Clock clock;

    public ReportService(PaymentRepository paymentRepository, MemberRepository memberRepository,
            MemberDeactivationRepository deactivationRepository, MemberBillingService billingService, Clock clock) {
        this.paymentRepository = paymentRepository;
        this.memberRepository = memberRepository;
        this.deactivationRepository = deactivationRepository;
        this.billingService = billingService;
        this.clock = clock;
    }

    public CashReport cash(YearMonth requested) {
        YearMonth month = orCurrent(requested);
        Map<PaymentMethod, PaymentMethodTotal> totals = paymentRepository
                .totalsByMethod(month.atDay(1), month.atEndOfMonth()).stream()
                .collect(Collectors.toMap(PaymentMethodTotal::paymentMethod, Function.identity()));

        List<MethodTotal> byMethod = Arrays.stream(PaymentMethod.values())
                .map(method -> totals.getOrDefault(method, new PaymentMethodTotal(method, BigDecimal.ZERO, 0)))
                .map(row -> new MethodTotal(row.paymentMethod(), row.paymentMethod().label(), row.total(), row.payments()))
                .toList();

        return new CashReport(month,
                byMethod.stream().map(MethodTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                byMethod.stream().mapToLong(MethodTotal::payments).sum(),
                byMethod,
                payers(month));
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

        return new MembersMovementReport(month,
                // Incluye a los que después se dieron de baja: ese mes fueron un alta igual.
                byDate(memberRepository.findByJoinedAtBetween(from, to).stream()
                        .map(member -> Movement.of(member, member.getJoinedAt()))),
                byDate(deactivationRepository.findReactivatedBetween(from, to).stream()
                        .map(deactivation -> movement(deactivation, deactivation.getReactivatedOn()))),
                byDate(deactivationRepository.findDeactivatedBetween(from, to).stream()
                        .map(deactivation -> movement(deactivation, deactivation.getDeactivatedOn()))));
    }

    // ----------------------------------------------------------------- auxiliares

    private YearMonth orCurrent(YearMonth month) {
        return month != null ? month : YearMonth.now(clock);
    }

    private static Payer payer(Member member, List<Payment> payments, YearMonth month, MemberBilling billing) {
        return new Payer(member.getId(), member.getFirstName(), member.getLastName(), member.isActive(),
                payments.getFirst().getPaidAt(),
                payments.stream().map(payment -> payment.getPaymentMethod().label()).distinct().toList(),
                payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add),
                YearMonth.from(member.getJoinedAt()).equals(month),
                billing.hasDebt());
    }

    private static Long daysOverdue(LocalDate dueDate, LocalDate today) {
        return dueDate == null ? null : Math.max(0, ChronoUnit.DAYS.between(dueDate, today));
    }

    private static Movement movement(MemberDeactivation deactivation, LocalDate date) {
        return Movement.of(deactivation.getMember(), date);
    }

    private static List<Movement> byDate(Stream<Movement> movements) {
        return movements.sorted(Comparator.comparing(Movement::date).thenComparing(Movement::memberId)).toList();
    }
}
