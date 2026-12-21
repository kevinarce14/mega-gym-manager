package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.TestcontainersConfiguration;
import com.megagym.common.exception.BusinessRuleException;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.price.PaymentMethod;
import com.megagym.price.PriceService;

/**
 * El circuito completo contra PostgreSQL real, con el reloj fijo en el 15/03/2027.
 *
 * NOT_SUPPORTED desactiva la transacción que @DataJpaTest abre en cada test: así cada llamada al
 * service abre y cierra la suya, como en la aplicación real, y se puede probar que un error deshace todo.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({ TestcontainersConfiguration.class, FeeService.class, BillingRules.class, PriceService.class,
        FeeServiceIntegrationTest.FixedClock.class })
class FeeServiceIntegrationTest {

    @TestConfiguration
    @EnableConfigurationProperties(BillingProperties.class) // @DataJpaTest no las carga
    static class FixedClock {

        @Bean
        Clock clock() {
            ZoneId zone = ZoneId.of("America/Argentina/Buenos_Aires");
            return Clock.fixed(LocalDate.of(2027, 3, 15).atTime(10, 0).atZone(zone).toInstant(), zone);
        }
    }

    @Autowired
    private FeeService service;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private JdbcTemplate jdbc;

    private Long memberId;

    @BeforeEach
    void createMember() {
        memberId = memberRepository.save(
                new Member("Ana", "Gómez", "5491130601712", LocalDate.of(2027, 3, 15))).getId();
    }

    @AfterEach
    void cleanUp() { // sin la transacción del test hay que limpiar a mano (es la base descartable)
        jdbc.update("DELETE FROM payments");
        jdbc.update("DELETE FROM fees");
        jdbc.update("DELETE FROM members");
    }

    private List<FeeResponse> payCash(int months, String amount) {
        return service.create(memberId, new FeeRequest(PaymentMethod.CASH, months, new BigDecimal(amount), null));
    }

    private static Long firstPaymentId(FeeResponse fee) {
        return fee.payments().getFirst().id();
    }

    @Test
    void parcialPagoDelSaldoYRenovacion() {
        FeeResponse partial = payCash(1, "20000").getFirst();
        assertThat(partial.id()).isNotNull();

        FeeResponse paid = service.addPayment(partial.id(),
                new PaymentRequest(PaymentMethod.TRANSFER, new BigDecimal("35000"), null));
        assertThat(paid.status()).isEqualTo(FeeStatus.PAID);
        assertThat(paid.payments()).extracting(PaymentResponse::id).hasSize(2).doesNotContainNull();

        assertThat(payCash(1, "55000").getFirst().periodStart()).isEqualTo(partial.periodEnd());
        assertThat(service.history(memberId)).extracting(FeeResponse::periodStart)
                .containsExactly(LocalDate.of(2027, 4, 15), LocalDate.of(2027, 3, 15));
    }

    @Test
    void anuladaPorErrorSePuedeCargarDeNuevoEnLaMismaFecha() {
        FeeResponse wrong = payCash(1, "55000").getFirst();

        FeeResponse voided = service.voidPayment(firstPaymentId(wrong), new VoidPaymentRequest("Era transferencia"));
        FeeResponse again = service.create(memberId,
                new FeeRequest(PaymentMethod.TRANSFER, 1, null, null)).getFirst();

        assertThat(voided.status()).isEqualTo(FeeStatus.VOIDED);
        assertThat(again.periodStart()).isEqualTo(wrong.periodStart());
        assertThat(again.amountDue()).isEqualByComparingTo("60000");
        assertThat(service.history(memberId)).hasSize(2);
    }

    @Test
    void noSePuedeAnularUnaCuotaDelMedioYElPagoQuedaIntacto() {
        List<FeeResponse> fees = payCash(2, "110000");
        VoidPaymentRequest reason = new VoidPaymentRequest("Error");

        assertThatThrownBy(() -> service.voidPayment(firstPaymentId(fees.getFirst()), reason))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("posteriores");
        // La excepción deshizo la transacción: nada quedó anulado.
        assertThat(service.history(memberId)).extracting(FeeResponse::status).containsOnly(FeeStatus.PAID);

        // De la más nueva a la más vieja sí se puede.
        service.voidPayment(firstPaymentId(fees.getLast()), reason);
        service.voidPayment(firstPaymentId(fees.getFirst()), reason);
        assertThat(service.history(memberId)).extracting(FeeResponse::status).containsOnly(FeeStatus.VOIDED);
    }

    @Test
    void anularUnaParteDeUnaCuotaConPosterioresDejaSaldo() {
        FeeResponse first = payCash(1, "20000").getFirst();
        FeeResponse paid = service.addPayment(first.id(),
                new PaymentRequest(PaymentMethod.CASH, new BigDecimal("35000"), null));
        payCash(1, "55000");

        FeeResponse updated = service.voidPayment(paid.payments().getLast().id(), new VoidPaymentRequest("Error"));

        assertThat(updated.status()).isEqualTo(FeeStatus.PARTIAL);
        assertThat(updated.balance()).isEqualByComparingTo("35000");
    }

    @Test
    void dosPagosSimultaneosNoSuperanElSaldo() throws Exception {
        Long feeId = payCash(1, "20000").getFirst().id();
        Callable<Boolean> payBalance = () -> {
            try {
                service.addPayment(feeId, new PaymentRequest(PaymentMethod.CASH, new BigDecimal("35000"), null));
                return true;
            } catch (BusinessRuleException alreadyPaid) {
                return false;
            }
        };

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> results = executor.invokeAll(List.of(payBalance, payBalance));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(service.history(memberId).getFirst().paidAmount()).isEqualByComparingTo("55000");
    }
}
