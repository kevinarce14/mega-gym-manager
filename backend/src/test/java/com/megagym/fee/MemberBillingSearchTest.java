package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.megagym.TestcontainersConfiguration;
import com.megagym.member.Member;
import com.megagym.member.MemberDeactivationRepository;
import com.megagym.member.PhotoConsentRepository;
import com.megagym.member.MemberFilter;
import com.megagym.member.MemberRepository;
import com.megagym.member.MemberService;
import com.megagym.member.MemberSummary;
import com.megagym.price.PaymentMethod;
import com.megagym.settings.SettingsRepository;
import com.megagym.settings.SettingsService;

import jakarta.persistence.EntityManager;

/** Estado, vencimiento y saldo en la lista de socios, contra PostgreSQL real. "Hoy" es el 15/03/2027. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class MemberBillingSearchTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 15);

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MemberDeactivationRepository deactivationRepository;

    @Autowired
    private PhotoConsentRepository consentRepository;

    @Autowired
    private FeeRepository feeRepository;

    @Autowired
    private SettingsRepository settingsRepository;

    @Autowired
    private EntityManager entityManager;

    private MemberService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atTime(10, 0).atZone(ZONE).toInstant(), ZONE);
        BillingRules rules = new BillingRules(new BillingProperties(LateFeeStart.PAYMENT_DATE));
        service = new MemberService(memberRepository, deactivationRepository, consentRepository,
                new MemberBillingService(feeRepository, rules, new SettingsService(settingsRepository), clock), clock);

        fee(member("Aldia"), LocalDate.of(2027, 4, 1), "55000");
        fee(member("Porvencer"), LocalDate.of(2027, 3, 17), "55000");
        fee(member("Vencido"), LocalDate.of(2027, 3, 1), "55000");
        fee(member("Inactivo"), LocalDate.of(2027, 1, 1), "55000");

        // Debe de dos cuotas y está al día por la más nueva.
        Member debtor = member("Deudor");
        fee(debtor, LocalDate.of(2027, 3, 10), "50000", "2000");
        fee(debtor, LocalDate.of(2027, 4, 10), "20000");

        // Su única cuota está anulada: es como si nunca hubiera pagado.
        fee(member("Anulado"), LocalDate.of(2027, 4, 10), "20000").getPayments().getFirst().voidWith("Error");

        entityManager.flush();
        entityManager.clear();
    }

    private Member member(String lastName) {
        return memberRepository.save(new Member("Ana", lastName, "5491130601712", LocalDate.of(2027, 3, 1)));
    }

    private Fee fee(Member member, LocalDate dueDate, String... payments) {
        LocalDate start = dueDate.minusMonths(1);
        Fee fee = new Fee(member, new FeePeriod(start, dueDate), new BigDecimal("55000.00"), PaymentMethod.CASH);
        for (String amount : payments) {
            fee.addPayment(new BigDecimal(amount), PaymentMethod.CASH, start);
        }
        return feeRepository.save(fee);
    }

    private List<String> lastNames(MemberStatus status, boolean withDebt) {
        return service.search(new MemberFilter(null, false, status, withDebt)).stream()
                .map(MemberSummary::lastName).toList();
    }

    private MemberBilling billingOf(String lastName) {
        return service.search(new MemberFilter(lastName, false, null, false)).getFirst().billing();
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', textBlock = """
            UP_TO_DATE | Aldia,Deudor
            DUE_SOON   | Porvencer
            OVERDUE    | Anulado,Vencido
            INACTIVE   | Inactivo
            """)
    void filtraPorEstado(MemberStatus status, String expected) {
        assertThat(lastNames(status, false)).containsExactly(expected.split(","));
    }

    @Test
    void filtraPorDeudaYSeCombinaConElEstado() {
        assertThat(lastNames(null, true)).containsExactly("Deudor");
        assertThat(lastNames(MemberStatus.UP_TO_DATE, true)).containsExactly("Deudor");
        assertThat(lastNames(MemberStatus.OVERDUE, true)).isEmpty();
    }

    @Test
    void sumaLosSaldosYUsaElUltimoVencimiento() {
        MemberBilling billing = billingOf("Deudor");

        assertThat(billing.balance()).isEqualByComparingTo("38000"); // 3.000 + 35.000
        assertThat(billing.dueDate()).isEqualTo(LocalDate.of(2027, 4, 10));
        assertThat(billing.statusLabel()).isEqualTo("Al día");
    }

    @Test
    void unaCuotaAnuladaNoCuenta() {
        MemberBilling billing = billingOf("Anulado");

        assertThat(billing.dueDate()).isNull();
        assertThat(billing.hasDebt()).isFalse();
    }

    @Test
    void laFichaTambienMuestraLaSituacion() {
        Long id = service.search(new MemberFilter("Porvencer", false, null, false)).getFirst().id();

        assertThat(service.get(id).billing().status()).isEqualTo(MemberStatus.DUE_SOON);
    }

    @Test
    void laListaHaceCuatroConsultasSinImportarCuantosSociosHaya() {
        Statistics statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        assertThat(lastNames(null, false)).hasSize(6);

        assertThat(statistics.getPrepareStatementCount()).isEqualTo(4); // socios, vencimientos, saldos y configuración
        statistics.setStatisticsEnabled(false);
    }
}
