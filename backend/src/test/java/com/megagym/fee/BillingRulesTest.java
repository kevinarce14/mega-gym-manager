package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.settings.Settings;
import com.megagym.settings.TestSettings;

/** Test unitario puro: sin Spring, sin base y sin mocks. Las fechas van como AAAA-MM-DD. */
class BillingRulesTest {

    private final BillingRules rules = rulesWith(LateFeeStart.PAYMENT_DATE);

    private static BillingRules rulesWith(LateFeeStart lateFeeStart) {
        return new BillingRules(new BillingProperties(lateFeeStart));
    }

    private static FeePeriod period(String start, String end) {
        return new FeePeriod(LocalDate.parse(start), LocalDate.parse(end));
    }

    @Nested
    class PrimeraCuota {

        @ParameterizedTest(name = "paga {0} -> vence {1}")
        @CsvSource({
                "2027-03-15, 2027-04-15",
                "2027-01-31, 2027-02-28", // febrero no tiene 31
                "2028-01-31, 2028-02-29", // año bisiesto
                "2027-03-31, 2027-04-30", // mes de 30 días
                "2027-02-28, 2027-03-28", // conserva el día 28, no salta al 31
                "2026-12-20, 2027-01-20"  // cambio de año
        })
        void venceElMismoDiaDelMesSiguiente(LocalDate paidAt, LocalDate dueDate) {
            assertThat(rules.nextPeriods(null, paidAt, 1)).containsExactly(new FeePeriod(paidAt, dueDate));
        }
    }

    @Nested
    class Renovacion {

        @ParameterizedTest(name = "vence {0}, paga {1} -> {2} a {3}")
        @CsvSource({
                "2027-04-15, 2027-04-10, 2027-04-15, 2027-05-15", // antes de vencer
                "2027-04-15, 2027-04-15, 2027-04-15, 2027-05-15", // el mismo día
                "2027-06-15, 2027-04-10, 2027-06-15, 2027-07-15"  // ya tenía meses adelantados
        })
        void siPagaATiempoArrancaDesdeElVencimiento(
                LocalDate lastDue, LocalDate paidAt, LocalDate start, LocalDate end) {
            assertThat(rules.nextPeriods(lastDue, paidAt, 1)).containsExactly(new FeePeriod(start, end));
        }

        @ParameterizedTest(name = "vence {0}, paga {1} -> vence {2}")
        @CsvSource({
                "2027-04-15, 2027-04-16, 2027-05-16", // un día tarde
                "2027-04-15, 2027-04-25, 2027-05-25",
                "2027-04-15, 2027-10-03, 2027-11-03"  // vuelve después de meses
        })
        void siPagaAtrasadoArrancaDesdeElPago(LocalDate lastDue, LocalDate paidAt, LocalDate end) {
            assertThat(rules.nextPeriods(lastDue, paidAt, 1)).containsExactly(new FeePeriod(paidAt, end));
        }

        @ParameterizedTest(name = "vence {0}, paga {1} -> {2} a {3}")
        @CsvSource({
                "2027-04-15, 2027-04-25, 2027-04-15, 2027-05-15", // conserva su día de pago
                "2027-04-15, 2027-05-14, 2027-04-15, 2027-05-15", // último día en que conviene continuar
                "2027-04-15, 2027-05-15, 2027-05-15, 2027-06-15", // la cuota vencería el mismo día del pago
                "2027-04-15, 2027-10-03, 2027-10-03, 2027-11-03"  // la cuota nacería vencida
        })
        void conLaOtraPoliticaContinuaDesdeElVencimientoAnterior(
                LocalDate lastDue, LocalDate paidAt, LocalDate start, LocalDate end) {
            assertThat(rulesWith(LateFeeStart.PREVIOUS_DUE_DATE).nextPeriods(lastDue, paidAt, 1))
                    .containsExactly(new FeePeriod(start, end));
        }
    }

    @Nested
    class PagoAdelantado {

        @Test
        void generaCuotasConsecutivas() {
            assertThat(rules.nextPeriods(null, LocalDate.of(2027, 3, 15), 3)).containsExactly(
                    period("2027-03-15", "2027-04-15"),
                    period("2027-04-15", "2027-05-15"),
                    period("2027-05-15", "2027-06-15"));
        }

        @Test
        void despuesDeFebreroRecuperaElDia31() {
            assertThat(rules.nextPeriods(null, LocalDate.of(2027, 1, 31), 3)).containsExactly(
                    period("2027-01-31", "2027-02-28"),
                    period("2027-02-28", "2027-03-31"),
                    period("2027-03-31", "2027-04-30"));
        }

        @Test
        void seSumaALaCuotaVigente() {
            assertThat(rules.nextPeriods(LocalDate.of(2027, 4, 15), LocalDate.of(2027, 4, 1), 2)).containsExactly(
                    period("2027-04-15", "2027-05-15"),
                    period("2027-05-15", "2027-06-15"));
        }

        @ParameterizedTest
        @ValueSource(ints = { 0, -1 })
        void rechazaCantidadesInvalidas(int months) {
            assertThatThrownBy(() -> rules.nextPeriods(null, LocalDate.of(2027, 3, 15), months))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("al menos 1");
        }
    }

    @Nested
    class Estado {

        private static final LocalDate JOINED = LocalDate.of(2027, 1, 15);

        @ParameterizedTest(name = "vence 2027-04-15, hoy {0} -> {1}")
        @CsvSource({
                "2027-04-01, UP_TO_DATE",
                "2027-04-11, UP_TO_DATE", // faltan 4 días
                "2027-04-12, DUE_SOON",   // faltan 3
                "2027-04-15, DUE_SOON",   // vence hoy: todavía está vigente
                "2027-04-16, OVERDUE",
                "2027-06-15, OVERDUE",    // 2 meses justos
                "2027-06-16, INACTIVE"    // más de 2 meses
        })
        void segunElVencimiento(LocalDate today, MemberStatus expected) {
            assertThat(rules.statusOf(LocalDate.of(2027, 4, 15), JOINED, today, TestSettings.settings())).isEqualTo(expected);
        }

        @ParameterizedTest(name = "alta 2027-01-15 sin pagos, hoy {0} -> {1}")
        @CsvSource({
                "2027-01-15, OVERDUE",
                "2027-03-15, OVERDUE",
                "2027-03-16, INACTIVE"
        })
        void siNuncaPagoCuentaDesdeElAlta(LocalDate today, MemberStatus expected) {
            assertThat(rules.statusOf(null, JOINED, today, TestSettings.settings())).isEqualTo(expected);
        }

        @Test
        void usaLosUmbralesConfigurados() {
            Settings custom = TestSettings.settings(7, 1);
            LocalDate dueDate = LocalDate.of(2027, 4, 15);

            assertThat(rules.statusOf(dueDate, JOINED, LocalDate.of(2027, 4, 8), custom)).isEqualTo(MemberStatus.DUE_SOON);
            assertThat(rules.statusOf(dueDate, JOINED, LocalDate.of(2027, 5, 16), custom)).isEqualTo(MemberStatus.INACTIVE);
        }
    }
}
