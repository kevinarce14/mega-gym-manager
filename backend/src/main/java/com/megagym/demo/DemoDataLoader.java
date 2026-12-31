package com.megagym.demo;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.daypass.DayPassPrice;
import com.megagym.daypass.DayPassPriceRepository;
import com.megagym.daypass.DayPassRequest;
import com.megagym.daypass.DayPassService;
import com.megagym.drink.DrinkResponse;
import com.megagym.drink.DrinkSaleRequest;
import com.megagym.drink.DrinkService;
import com.megagym.fee.FeeRequest;
import com.megagym.fee.FeeResponse;
import com.megagym.fee.FeeService;
import com.megagym.fee.MemberBillingService;
import com.megagym.fee.PaymentRequest;
import com.megagym.fee.VoidPaymentRequest;
import com.megagym.member.Member;
import com.megagym.member.MemberDeactivation;
import com.megagym.member.MemberDeactivationRepository;
import com.megagym.member.MemberPhotoService;
import com.megagym.member.MemberRepository;
import com.megagym.member.MemberRequest;
import com.megagym.member.MemberService;
import com.megagym.member.PhotoConsentRequest;
import com.megagym.member.PhotoConsentService;
import com.megagym.price.PaymentMethod;
import com.megagym.price.Price;
import com.megagym.price.PriceRepository;
import com.megagym.price.PriceService;
import com.megagym.reminder.ReminderLog;
import com.megagym.reminder.ReminderLogRepository;

import jakarta.persistence.EntityManager;

/**
 * Carga los datos de la demo si la base está vacía (la llama DemoStartup al arrancar). Es un "seed", como el de Prisma.
 *
 * Socios, cuotas, pagos y fotos se registran con los mismos servicios que usa la app: así los datos
 * cumplen todas sus reglas. Solo se guarda directo en la base lo que los servicios no permiten con
 * fechas pasadas: precios viejos, bajas y recordatorios.
 */
@Component
@Profile("demo")
public class DemoDataLoader {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private static final int SETTLED_AFTER_DAYS = 5;

    private final DemoProperties properties;
    private final MemberService memberService;
    private final FeeService feeService;
    private final MemberBillingService billingService;
    private final MemberPhotoService photoService;
    private final PhotoConsentService consentService;
    private final PriceService priceService;
    private final DayPassService dayPassService;
    private final DrinkService drinkService;
    private final MemberRepository memberRepository;
    private final MemberDeactivationRepository deactivationRepository;
    private final PriceRepository priceRepository;
    private final DayPassPriceRepository dayPassPriceRepository;
    private final ReminderLogRepository reminderRepository;
    private final EntityManager entityManager;
    private final Clock clock;

    public DemoDataLoader(DemoProperties properties, MemberService memberService, FeeService feeService,
            MemberBillingService billingService,
            MemberPhotoService photoService, PhotoConsentService consentService, PriceService priceService,
            DayPassService dayPassService, DrinkService drinkService,
            MemberRepository memberRepository, MemberDeactivationRepository deactivationRepository,
            PriceRepository priceRepository, DayPassPriceRepository dayPassPriceRepository,
            ReminderLogRepository reminderRepository, EntityManager entityManager, Clock clock) {
        this.properties = properties;
        this.memberService = memberService;
        this.feeService = feeService;
        this.billingService = billingService;
        this.photoService = photoService;
        this.consentService = consentService;
        this.priceService = priceService;
        this.dayPassService = dayPassService;
        this.drinkService = drinkService;
        this.memberRepository = memberRepository;
        this.deactivationRepository = deactivationRepository;
        this.priceRepository = priceRepository;
        this.dayPassPriceRepository = dayPassPriceRepository;
        this.reminderRepository = reminderRepository;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    @Transactional // todo o nada: si algo falla, la base no queda a medio cargar
    public void load() {
        if (memberRepository.count() > 0) {
            log.info("Demo: se conservan los datos que ya estaban. Para volver a empezar: demo.cmd reset");
            return;
        }
        LocalDate today = LocalDate.now(clock);
        loadPrices(today);
        loadDayPasses(today);
        loadDrinkSales(today);
        for (int i = 0; i < DemoMembers.ALL.size(); i++) {
            load(DemoMembers.ALL.get(i), i + 1, today);
            // Hibernate revisa si cambió algo de todo lo que tiene en memoria antes de cada consulta. Guardar
            // y vaciar después de cada socio evita que la carga se vuelva cada vez más lenta.
            entityManager.flush();
            entityManager.clear();
        }
        log.info("Demo: se cargaron {} socios inventados.", DemoMembers.ALL.size());
    }

    /** Dos aumentos en los últimos seis meses, para que haya historial y las cuotas viejas valgan menos. */
    private void loadPrices(LocalDate today) {
        priceRepository.deleteAllInBatch(); // los precios reales rigen desde una fecha fija
        LocalDate thisMonth = today.withDayOfMonth(1);
        savePrices(45_000, 50_000, thisMonth.minusYears(3));
        savePrices(50_000, 55_000, thisMonth.minusMonths(6));
        savePrices(55_000, 60_000, thisMonth.minusMonths(2));
    }

    /** Pocos, como en la vida real: la mayoría paga el mes. */
    private void loadDayPasses(LocalDate today) {
        dayPassPriceRepository.deleteAllInBatch();
        dayPassPriceRepository.save(new DayPassPrice(BigDecimal.valueOf(10_000), today.withDayOfMonth(1).minusYears(3)));
        dayPassService.create(new DayPassRequest(PaymentMethod.CASH, null, today.minusDays(33)));
        dayPassService.create(new DayPassRequest(PaymentMethod.CASH, null, today.minusDays(24)));
        dayPassService.create(new DayPassRequest(PaymentMethod.MERCADO_PAGO, null, today.minusDays(11)));
        dayPassService.create(new DayPassRequest(PaymentMethod.CASH, null, today.minusDays(2)));
    }

    /** Una venta cada dos días, durante los últimos dos meses, alternando las bebidas de la lista. */
    private void loadDrinkSales(LocalDate today) {
        List<DrinkResponse> drinks = drinkService.list();
        for (int i = 0; i < 30; i++) {
            PaymentMethod method = i % 4 == 3 ? PaymentMethod.MERCADO_PAGO : PaymentMethod.CASH;
            LocalDate soldAt = today.minusDays(i * 2L);
            boolean other = i % 10 == 9;
            drinkService.sell(other
                    ? new DrinkSaleRequest(method, null, null, BigDecimal.valueOf(2_800), soldAt)
                    : new DrinkSaleRequest(method, drinks.get(i % drinks.size()).id(), i % 5 == 4 ? 2 : 1, null, soldAt));
        }
    }

    private void savePrices(int cash, int other, LocalDate validFrom) {
        for (PaymentMethod method : PaymentMethod.values()) {
            int amount = method == PaymentMethod.CASH ? cash : other;
            priceRepository.save(new Price(method, BigDecimal.valueOf(amount), validFrom));
        }
    }

    private void load(DemoMember demo, int number, LocalDate today) {
        PaymentPlan plan = demo.neverPaid() ? null : PaymentPlan.of(demo, today);
        LocalDate joinedAt = plan == null ? today.minusDays(demo.getJoinedDaysAgo()) : plan.dates().getFirst();

        Long memberId = memberService.create(request(demo, number, joinedAt)).id();
        if (demo.getPhoto() != null) {
            consentService.register(memberId, new PhotoConsentRequest(true, joinedAt, null, null));
            photoService.save(memberId, readPhoto(demo.getPhoto()));
        } else if (demo.isWithDni()) { // a los de registro incompleto todavía no se les preguntó
            consentService.register(memberId, new PhotoConsentRequest(false, null, null, null));
        }
        if (plan != null) {
            registerPayments(memberId, demo, plan);
        }

        Member member = memberRepository.findById(memberId).orElseThrow();
        if (demo.getAwayMonths() > 0) {
            // Se fue al vencer la cuota anterior y volvió el día del último pago.
            LocalDate leftOn = plan.dates().get(plan.dates().size() - 2).plusMonths(1);
            MemberDeactivation deactivation = new MemberDeactivation(member, leftOn);
            deactivation.reactivatedOn(plan.dates().getLast());
            deactivationRepository.save(deactivation);
        }
        if (demo.getReminder() != null) {
            Instant sentAt = clock.instant().minus(demo.getRemindedDaysAgo(), ChronoUnit.DAYS);
            reminderRepository.save(new ReminderLog(member, demo.getReminder(),
                    billingService.of(member).dueDate(), sentAt));
        }
        if (demo.getLeftDaysAgo() != null) {
            member.deactivate();
            deactivationRepository.save(new MemberDeactivation(member, today.minusDays(demo.getLeftDaysAgo())));
        }
    }

    /** Datos personales inventados: ni el DNI, ni el email, ni el teléfono pueden ser de alguien real. */
    private MemberRequest request(DemoMember demo, int number, LocalDate joinedAt) {
        // Los números de abonado no empiezan con 0, así que 11 0000-00XX no existe.
        String phone = properties.phone() == null || properties.phone().isBlank()
                ? "11 0000-00%02d".formatted(number)
                : properties.phone();
        // Los DNI de 99 millones no están asignados. example.com está reservado para ejemplos.
        String dni = demo.isWithDni() ? String.valueOf(99_000_000 + number * 7_919) : null;
        String email = number % 3 == 0 ? null : "socio%02d@example.com".formatted(number);
        LocalDate birthDate = LocalDate.of(1965 + number * 7 % 42, 1 + number * 5 % 12, 1 + number * 11 % 28);
        return new MemberRequest(demo.getFirstName(), demo.getLastName(), phone, dni,
                demo.isWithDni() ? birthDate : null, demo.isWithDni() ? email : null, demo.getNotes(), joinedAt);
    }

    private void registerPayments(Long memberId, DemoMember demo, PaymentPlan plan) {
        PaymentMethod method = demo.getMethod();
        int last = plan.dates().size() - 1;

        for (int i = 0; i < last; i++) {
            int balance = i == 0 ? demo.getFirstFeeBalance() : 0;
            pay(memberId, method, 1, balance, plan.dates().get(i));
        }

        LocalDate paidAt = plan.dates().get(last);
        if (demo.isVoidedPayment()) {
            FeeResponse wrong = pay(memberId, PaymentMethod.CASH, 1, 0, paidAt);
            feeService.voidPayment(wrong.payments().getFirst().id(),
                    new VoidPaymentRequest("Se cargó como efectivo y era una transferencia"));
        }
        FeeResponse fee = pay(memberId, method, plan.lastMonths(), demo.getBalance(), paidAt);
        if (demo.isSettled()) {
            feeService.addPayment(fee.id(), new PaymentRequest(PaymentMethod.TRANSFER, fee.balance(),
                    paidAt.plusDays(SETTLED_AFTER_DAYS)));
        }
    }

    /** Registra un pago que cubre uno o más meses y devuelve la última cuota, que es la que queda con el saldo. */
    private FeeResponse pay(Long memberId, PaymentMethod method, int months, int balance, LocalDate paidAt) {
        BigDecimal amount = priceService.currentAmount(method, paidAt)
                .multiply(BigDecimal.valueOf(months))
                .subtract(BigDecimal.valueOf(balance));
        return feeService.create(memberId, new FeeRequest(method, months, amount, paidAt)).getLast();
    }

    private static byte[] readPhoto(String name) {
        String path = "demo/photos/%s.png".formatted(name.toLowerCase(Locale.ROOT));
        try (InputStream input = new ClassPathResource(path).getInputStream()) {
            return input.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer la foto de demo " + path, e);
        }
    }

    /**
     * Días en que pagó un socio, del más viejo al más nuevo, y meses que cubre el último pago.
     * Se calcula hacia atrás desde el vencimiento que tiene que mostrar.
     */
    record PaymentPlan(List<LocalDate> dates, int lastMonths) {

        static PaymentPlan of(DemoMember demo, LocalDate today) {
            int lastMonths = demo.getPrepaidMonths();
            LocalDate lastStart;
            if (demo.getPaidDaysAgo() != null) {
                lastStart = today.minusDays(demo.getPaidDaysAgo());
            } else {
                LocalDate dueDate = today.plusDays(demo.getDueInDays());
                // Un vencimiento el 31 no puede salir de un mes de 30 días: en ese caso pagó un mes más.
                while (!dueDate.minusMonths(lastMonths).plusMonths(lastMonths).equals(dueDate)) {
                    lastMonths++;
                }
                lastStart = dueDate.minusMonths(lastMonths);
            }

            LocalDate[] dates = new LocalDate[demo.getPayments()];
            LocalDate next = lastStart;
            dates[dates.length - 1] = lastStart;
            for (int i = dates.length - 2; i >= 0; i--) {
                // Entre 0 y 3 días de atraso en cada renovación, como en la vida real.
                boolean beforeLast = i == dates.length - 2;
                int late = beforeLast && demo.isPaidEarly() ? 0 : i % 4;
                next = next.minusMonths(1L + (beforeLast ? demo.getAwayMonths() : 0)).minusDays(late);
                dates[i] = next;
            }
            if (demo.isPaidEarly()) {
                dates[dates.length - 1] = lastStart.minusDays(2);
            }
            return new PaymentPlan(List.of(dates), lastMonths);
        }
    }
}
