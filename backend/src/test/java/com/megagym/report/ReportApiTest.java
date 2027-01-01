package com.megagym.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.TestcontainersConfiguration;
import com.megagym.daypass.DayPass;
import com.megagym.daypass.DayPassRepository;
import com.megagym.drink.DrinkSale;
import com.megagym.drink.DrinkSaleRepository;
import com.megagym.fee.Fee;
import com.megagym.fee.FeePeriod;
import com.megagym.fee.FeeRepository;
import com.megagym.member.Member;
import com.megagym.member.MemberDeactivation;
import com.megagym.member.MemberDeactivationRepository;
import com.megagym.member.MemberRepository;
import com.megagym.price.PaymentMethod;

/**
 * Reportes con la aplicación completa. Cada test se deshace al terminar (@Transactional).
 * Los de un mes usan mayo de 2030, para no mezclarse con los datos que dejan otros tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
@Transactional
class ReportApiTest {

    private static final LocalDate MAY_1 = LocalDate.of(2030, 5, 1);
    private static final LocalDate MAY_31 = LocalDate.of(2030, 5, 31);

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MemberDeactivationRepository deactivationRepository;

    @Autowired
    private FeeRepository feeRepository;

    @Autowired
    private DayPassRepository dayPassRepository;

    @Autowired
    private DrinkSaleRepository drinkSaleRepository;

    @Autowired
    private Clock clock;

    private MvcTestResult get(String uri) {
        return mvc.get().uri(uri).exchange();
    }

    private Member member(String lastName, LocalDate joinedAt) {
        return memberRepository.save(new Member("Ana", lastName, "5491130601712", joinedAt));
    }

    private Fee fee(Member member, LocalDate start) {
        return new Fee(member, new FeePeriod(start, start.plusMonths(1)), new BigDecimal("55000.00"), PaymentMethod.CASH);
    }

    private void feeDueInDays(Member member, int days, String paid) {
        LocalDate start = LocalDate.now(clock).plusDays(days).minusMonths(1);
        Fee fee = new Fee(member, new FeePeriod(start, LocalDate.now(clock).plusDays(days)),
                new BigDecimal("55000.00"), PaymentMethod.CASH);
        fee.addPayment(new BigDecimal(paid), PaymentMethod.CASH, start);
        feeRepository.save(fee);
    }

    @Test
    void laCajaSumaLosPagosDelMesPorMedioSinLosAnulados() {
        Fee fee = fee(member("Gómez", MAY_1), MAY_1);
        fee.addPayment(new BigDecimal("1000"), PaymentMethod.CASH, MAY_1.minusDays(1)); // abril
        fee.addPayment(new BigDecimal("20000"), PaymentMethod.CASH, MAY_1);
        fee.addPayment(new BigDecimal("5000.50"), PaymentMethod.CASH, MAY_31);
        fee.addPayment(new BigDecimal("10000"), PaymentMethod.TRANSFER, MAY_31);
        fee.addPayment(new BigDecimal("3000"), PaymentMethod.TRANSFER, MAY_31).voidWith("Error");
        fee.addPayment(new BigDecimal("2000"), PaymentMethod.CASH, MAY_31.plusDays(1)); // junio
        feeRepository.save(fee);

        var result = get("/api/reports/cash?month=2030-05");

        assertThat(result).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                { "month": "2030-05", "total": 35000.50, "payments": 3, "byMethod": [
                    { "paymentMethod": "CASH", "paymentMethodLabel": "Efectivo", "total": 25000.50, "payments": 2 },
                    { "paymentMethod": "MERCADO_PAGO", "total": 0, "payments": 0 },
                    { "paymentMethod": "TRANSFER", "total": 10000.00, "payments": 1 } ] }
                """);
    }

    @Test
    void laCajaListaUnaVezACadaSocioQuePagoEnElOrdenEnQuePagaron() {
        Fee inParts = fee(member("Enpartes", MAY_1.minusYears(1)), MAY_1);
        inParts.addPayment(new BigDecimal("20000"), PaymentMethod.CASH, MAY_1.plusDays(4));
        inParts.addPayment(new BigDecimal("30000"), PaymentMethod.TRANSFER, MAY_31);
        feeRepository.save(inParts);
        Member left = member("Sefue", MAY_1);
        Fee first = fee(left, MAY_1);
        first.addPayment(new BigDecimal("55000"), PaymentMethod.CASH, MAY_1);
        feeRepository.save(first);
        left.deactivate();
        Fee voided = fee(member("Anulado", MAY_1), MAY_1);
        voided.addPayment(new BigDecimal("55000"), PaymentMethod.CASH, MAY_1).voidWith("Error");
        feeRepository.save(voided);
        Fee april = fee(member("Abril", MAY_1.minusDays(1)), MAY_1.minusDays(1));
        april.addPayment(new BigDecimal("55000"), PaymentMethod.CASH, MAY_1.minusDays(1));
        feeRepository.save(april);

        var result = get("/api/reports/cash?month=2030-05");

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.payers.length()").isEqualTo(2);
        assertThat(result).bodyJson().isLenientlyEqualTo("""
                { "total": 105000.00, "payers": [
                    { "lastName": "Sefue", "active": false, "paidAt": "2030-05-01", "total": 55000.00,
                      "paymentMethodLabels": ["Efectivo"], "joinedThisMonth": true, "hasDebt": false },
                    { "lastName": "Enpartes", "active": true, "paidAt": "2030-05-05", "total": 50000.00,
                      "paymentMethodLabels": ["Efectivo", "Transferencia"], "joinedThisMonth": false,
                      "hasDebt": true } ] }
                """);
    }

    @Test
    void laCajaSumaLosPagosPorDiaYLosListaAparteDeLosSocios() {
        Fee fee = fee(member("Gómez", MAY_1), MAY_1);
        fee.addPayment(new BigDecimal("55000"), PaymentMethod.CASH, MAY_1);
        feeRepository.save(fee);
        dayPassRepository.save(new DayPass(PaymentMethod.TRANSFER, new BigDecimal("10000.00"), MAY_31));
        dayPassRepository.save(new DayPass(PaymentMethod.CASH, new BigDecimal("9000.50"), MAY_1));
        dayPassRepository.save(new DayPass(PaymentMethod.CASH, new BigDecimal("10000.00"), MAY_1.minusDays(1))); // abril
        dayPassRepository.save(new DayPass(PaymentMethod.CASH, new BigDecimal("10000.00"), MAY_31.plusDays(1))); // junio
        DayPass voided = new DayPass(PaymentMethod.CASH, new BigDecimal("10000.00"), MAY_1);
        voided.voidWith("Error");
        dayPassRepository.save(voided);

        var result = get("/api/reports/cash?month=2030-05");

        assertThat(result).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                { "total": 74000.50, "payments": 3, "byMethod": [
                    { "paymentMethod": "CASH", "total": 64000.50, "payments": 2 },
                    { "paymentMethod": "MERCADO_PAGO", "total": 0, "payments": 0 },
                    { "paymentMethod": "TRANSFER", "total": 10000.00, "payments": 1 } ],
                  "dayPasses": { "total": 19000.50, "items": [
                    { "paidAt": "2030-05-01", "amount": 9000.50, "paymentMethodLabel": "Efectivo" },
                    { "paidAt": "2030-05-31", "amount": 10000.00, "paymentMethodLabel": "Transferencia" } ] } }
                """);
        assertThat(result).bodyJson().extractingPath("$.payers.length()").isEqualTo(1);
    }

    private DrinkSale drinkSale(String name, int quantity, String amount, PaymentMethod method, LocalDate soldAt) {
        return drinkSaleRepository.save(new DrinkSale(name, quantity, new BigDecimal(amount), method, soldAt));
    }

    @Test
    void laCajaSumaLasBebidasYLasAgrupa() {
        dayPassRepository.save(new DayPass(PaymentMethod.CASH, new BigDecimal("10000.00"), MAY_1));
        drinkSale("Agua chica", 1, "2000.00", PaymentMethod.CASH, MAY_1);
        drinkSale("Powerade", 1, "3500.00", PaymentMethod.TRANSFER, MAY_1);
        drinkSale("Agua chica", 2, "4400.00", PaymentMethod.CASH, MAY_31); // ya con otro precio
        drinkSale("Agua chica", 1, "2000.00", PaymentMethod.CASH, MAY_1.minusDays(1)); // abril
        drinkSale("Agua chica", 1, "2000.00", PaymentMethod.CASH, MAY_31.plusDays(1)); // junio
        drinkSale("Agua chica", 1, "2000.00", PaymentMethod.CASH, MAY_1).voidWith("Error");

        assertThat(get("/api/reports/cash?month=2030-05")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                { "total": 19900.00, "payments": 4, "byMethod": [
                    { "paymentMethod": "CASH", "total": 16400.00, "payments": 3 },
                    { "paymentMethod": "MERCADO_PAGO", "total": 0, "payments": 0 },
                    { "paymentMethod": "TRANSFER", "total": 3500.00, "payments": 1 } ],
                  "drinks": { "total": 9900.00, "units": 4,
                    "byDrink": [ { "drinkName": "Agua chica", "units": 3, "total": 6400.00 },
                                 { "drinkName": "Powerade", "units": 1, "total": 3500.00 } ],
                    "items": [ { "soldAt": "2030-05-31", "quantity": 2 },
                               { "soldAt": "2030-05-01", "drinkName": "Powerade" },
                               { "soldAt": "2030-05-01", "drinkName": "Agua chica" } ] } }
                """);
    }

    @Test
    void sinMesUsaElActual() {
        String current = YearMonth.now(clock).toString();

        assertThat(get("/api/reports/cash")).hasStatusOk().bodyJson().extractingPath("$.month").isEqualTo(current);
        assertThat(get("/api/reports/members-movement")).hasStatusOk().bodyJson()
                .extractingPath("$.month").isEqualTo(current);
    }

    @ParameterizedTest
    @ValueSource(strings = {"cash?month=2030-13", "members-movement?month=mayo"})
    void unMesInvalidoDevuelve400(String uri) {
        assertThat(get("/api/reports/" + uri)).hasStatus(400).bodyJson()
                .extractingPath("$.detail").asString().contains("\"month\"");
    }

    @Test
    void losMorososVanDelMasAtrasadoAlMenosYConElTotal() {
        // Otros tests comparten esta base y dejan socios cargados: se dan de baja dentro de la transacción.
        memberRepository.findByActiveTrue().forEach(Member::deactivate);
        LocalDate today = LocalDate.now(clock);
        feeDueInDays(member("Aldia", today), 20, "55000");
        feeDueInDays(member("Debealdia", today), 20, "20000");
        feeDueInDays(member("Vencido", today), -5, "55000");
        feeDueInDays(member("Inactivo", today), -100, "55000");
        feeDueInDays(member("Inactivodebe", today), -100, "50000");
        member("Nuncapago", today);

        var result = get("/api/reports/debtors");

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.debtors[*].member.lastName").asArray()
                .containsExactly("Inactivodebe", "Vencido", "Debealdia", "Nuncapago");
        assertThat(result).bodyJson().extractingPath("$.debtors[*].daysOverdue").asArray()
                .containsExactly(100, 5, 0, null);
        assertThat(result).bodyJson().extractingPath("$.totalBalance").isEqualTo(40000.00);
    }

    @Test
    void altasReactivacionesYBajasDelMes() {
        member("Abril", MAY_1.minusDays(1));
        member("Junio", MAY_31.plusDays(1));
        member("Alta", MAY_31);
        Member back = member("Volvio", MAY_1);
        MemberDeactivation closed = new MemberDeactivation(back, LocalDate.of(2030, 5, 10));
        closed.reactivatedOn(LocalDate.of(2030, 5, 20));
        deactivationRepository.save(closed);
        Member gone = member("Sefue", LocalDate.of(2029, 1, 1));
        gone.deactivate();
        deactivationRepository.save(new MemberDeactivation(gone, MAY_31));

        assertThat(get("/api/reports/members-movement?month=2030-05")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                { "joined":   [ { "lastName": "Volvio", "date": "2030-05-01" }, { "lastName": "Alta", "date": "2030-05-31" } ],
                  "returned": [ { "lastName": "Volvio", "date": "2030-05-20", "active": true } ],
                  "left":     [ { "lastName": "Volvio", "date": "2030-05-10" },
                                { "lastName": "Sefue", "date": "2030-05-31", "active": false } ] }
                """);
    }

    @Test
    void lasAltasIndicanQuienTodaviaNoPago() {
        Fee paid = fee(member("Pago", MAY_1), MAY_1);
        paid.addPayment(new BigDecimal("20000"), PaymentMethod.CASH, MAY_1);
        feeRepository.save(paid);
        Fee voided = fee(member("Anulado", MAY_1.plusDays(1)), MAY_1);
        voided.addPayment(new BigDecimal("55000"), PaymentMethod.CASH, MAY_1).voidWith("Error");
        feeRepository.save(voided);
        // Se fue y volvió dos veces en el mismo mes: aparece repetido y no tiene que romper el reporte.
        Member twice = member("Dosveces", MAY_1.plusDays(2));
        for (int day : new int[] {10, 20}) {
            MemberDeactivation closed = new MemberDeactivation(twice, MAY_1.withDayOfMonth(day));
            closed.reactivatedOn(MAY_1.withDayOfMonth(day + 1));
            deactivationRepository.save(closed);
        }

        var result = get("/api/reports/members-movement?month=2030-05");

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.joined[*].neverPaid").asArray()
                .containsExactly(false, true, true);
        assertThat(result).bodyJson().extractingPath("$.returned[*].neverPaid").asArray().containsExactly(true, true);
    }

    @Test
    void darDeBajaQuedaEnElReporteSalvoQueSeDeshagaElMismoDia() {
        Long id = member("Equivocado", LocalDate.of(2020, 1, 1)).getId();
        String leftIds = "$.left[?(@.memberId == " + id + ")]";

        assertThat(mvc.delete().uri("/api/members/" + id).exchange()).hasStatus(204);
        assertThat(get("/api/reports/members-movement")).bodyJson().extractingPath(leftIds).asArray().hasSize(1);

        assertThat(mvc.post().uri("/api/members/" + id + "/reactivate").exchange()).hasStatusOk();
        assertThat(get("/api/reports/members-movement")).bodyJson().extractingPath(leftIds).asArray().isEmpty();
        assertThat(get("/api/reports/members-movement")).bodyJson()
                .extractingPath("$.returned[?(@.memberId == " + id + ")]").asArray().isEmpty();
    }
}
