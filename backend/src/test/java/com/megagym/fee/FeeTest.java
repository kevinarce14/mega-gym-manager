package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.member.Member;
import com.megagym.price.PaymentMethod;

/** Test unitario de la cuota y sus pagos: saldos y estados, sin base de datos. */
class FeeTest {

    private static final LocalDate PAID_AT = LocalDate.of(2027, 3, 15);

    private final Fee fee = new Fee(
            new Member("Ana", "Gómez", "5491130601712", PAID_AT),
            new FeePeriod(PAID_AT, PAID_AT.plusMonths(1)),
            new BigDecimal("55000.00"), PaymentMethod.CASH);

    private Payment pay(String amount) {
        return fee.addPayment(new BigDecimal(amount), PaymentMethod.CASH, PAID_AT);
    }

    private void assertFee(FeeStatus status, String balance) {
        assertThat(fee.getStatus()).isEqualTo(status);
        assertThat(fee.balance()).isEqualByComparingTo(balance);
    }

    @Test
    void pagoCompleto() {
        pay("55000"); // sin decimales: compara el valor, no la escala
        assertFee(FeeStatus.PAID, "0");
    }

    @Test
    void variosPagosParcialesCompletanLaCuota() {
        pay("20000");
        assertFee(FeeStatus.PARTIAL, "35000");
        pay("34999.99");
        assertFee(FeeStatus.PARTIAL, "0.01");
        pay("0.01");
        assertFee(FeeStatus.PAID, "0");
        assertThat(fee.getPayments()).hasSize(3);
    }

    @Test
    void rechazaPagarMasQueElSaldo() {
        pay("20000");

        assertThatThrownBy(() -> pay("35000.01"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("$35.000)");
        assertFee(FeeStatus.PARTIAL, "35000");
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "-100" })
    void rechazaMontosNoPositivos(String amount) {
        assertThatThrownBy(() -> pay(amount)).isInstanceOf(BusinessRuleException.class);
        assertThat(fee.getPayments()).isEmpty();
    }

    @Test
    void anularUnPagoDevuelveElSaldo() {
        pay("20000");
        Payment wrong = pay("35000");

        wrong.voidWith("  Monto equivocado ");

        assertFee(FeeStatus.PARTIAL, "35000");
        assertThat(wrong.isVoided()).isTrue();
        assertThat(wrong.getVoidReason()).isEqualTo("Monto equivocado");
        assertThat(fee.getPayments()).hasSize(2); // sigue en el historial
    }

    @Test
    void anularTodosLosPagosAnulaLaCuota() {
        pay("20000").voidWith("Socio equivocado");

        assertFee(FeeStatus.VOIDED, "0");
        assertThatThrownBy(() -> pay("1000"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("anulada");
    }

    @Test
    void noSePuedeAnularDosVeces() {
        Payment payment = pay("20000");
        payment.voidWith("Error");

        assertThatThrownBy(() -> payment.voidWith("Otra vez")).isInstanceOf(BusinessRuleException.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "", "  " })
    void anularExigeMotivo(String reason) {
        Payment payment = pay("20000");

        assertThatThrownBy(() -> payment.voidWith(reason)).isInstanceOf(BusinessRuleException.class);
        assertThat(payment.isVoided()).isFalse();
    }

    @Test
    void laListaDePagosNoSePuedeModificarDesdeAfuera() {
        assertThatThrownBy(() -> fee.getPayments().clear()).isInstanceOf(UnsupportedOperationException.class);
    }
}
