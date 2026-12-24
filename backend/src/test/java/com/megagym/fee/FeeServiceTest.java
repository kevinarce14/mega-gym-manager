package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.price.PaymentMethod;
import com.megagym.price.PriceService;

/**
 * Test unitario: repositorios y precios simulados, reloj fijo en el 15/03/2027.
 * BillingRules es la real: no tiene dependencias externas, así que simularla no aportaría nada.
 */
@ExtendWith(MockitoExtension.class)
class FeeServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 15);
    private static final Long MEMBER_ID = 1L;

    @Mock
    private FeeRepository feeRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PriceService priceService;

    private FeeService service;

    private final Member member = new Member("Ana", "Gómez", "5491130601712", TODAY);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atTime(10, 0).atZone(ZONE).toInstant(), ZONE);
        BillingRules rules = new BillingRules(new BillingProperties(LateFeeStart.PAYMENT_DATE, 3, 2));
        service = new FeeService(feeRepository, memberRepository, priceService, rules, clock);
    }

    private Fee feeStarting(LocalDate start) {
        return new Fee(member, new FeePeriod(start, start.plusMonths(1)),
                new BigDecimal("55000.00"), PaymentMethod.CASH);
    }

    private static FeeRequest cash(Integer months, String amount, LocalDate paidAt) {
        return new FeeRequest(PaymentMethod.CASH, months, amount == null ? null : new BigDecimal(amount), paidAt);
    }

    @Nested
    class Create {

        @BeforeEach
        void givenActiveMemberAndPrice() {
            // lenient: los tests de errores no llegan a usar todas estas respuestas
            lenient().when(memberRepository.findByIdAndActiveTrue(MEMBER_ID)).thenReturn(Optional.of(member));
            lenient().when(priceService.currentAmount(any(), any())).thenReturn(new BigDecimal("55000.00"));
            lenient().when(feeRepository.saveAll(anyIterable())).thenAnswer(call -> call.getArgument(0));
        }

        private void givenLastDueDate(LocalDate dueDate) {
            when(feeRepository.findFirstByMemberIdAndStatusNotOrderByPeriodEndDesc(MEMBER_ID, FeeStatus.VOIDED))
                    .thenReturn(Optional.of(feeStarting(dueDate.minusMonths(1))));
        }

        @Test
        void soloConElMedioDePagoRegistraUnMesCompletoHoy() {
            List<FeeResponse> fees = service.create(MEMBER_ID, cash(null, null, null));

            assertThat(fees).singleElement().satisfies(fee -> {
                assertThat(fee.periodStart()).isEqualTo(TODAY);
                assertThat(fee.periodEnd()).isEqualTo(LocalDate.of(2027, 4, 15));
                assertThat(fee.status()).isEqualTo(FeeStatus.PAID);
                assertThat(fee.balance()).isEqualByComparingTo("0");
                assertThat(fee.payments()).singleElement()
                        .satisfies(payment -> assertThat(payment.paidAt()).isEqualTo(TODAY));
            });
        }

        @Test
        void laVistaPreviaCalculaLoMismoQueElRegistroYNoGuardaNada() {
            givenLastDueDate(LocalDate.of(2027, 3, 20));

            FeePreviewResponse preview = service.preview(
                    MEMBER_ID, new FeePreviewRequest(PaymentMethod.CASH, 3, null));
            verify(feeRepository, never()).saveAll(anyIterable());

            List<FeeResponse> fees = service.create(MEMBER_ID, cash(3, null, null));
            assertThat(preview.periodStart()).isEqualTo(fees.getFirst().periodStart());
            assertThat(preview.periodEnd()).isEqualTo(fees.getLast().periodEnd());
            assertThat(preview.total()).isEqualByComparingTo("165000");
        }

        @Test
        void pagoParcialDejaSaldo() {
            FeeResponse fee = service.create(MEMBER_ID, cash(1, "20000", null)).getFirst();

            assertThat(fee.status()).isEqualTo(FeeStatus.PARTIAL);
            assertThat(fee.amountDue()).isEqualByComparingTo("55000");
            assertThat(fee.balance()).isEqualByComparingTo("35000");
        }

        @Test
        void siPagaAntesDeVencerNoPierdeDias() {
            givenLastDueDate(LocalDate.of(2027, 3, 20));

            FeeResponse fee = service.create(MEMBER_ID, cash(1, null, null)).getFirst();

            assertThat(fee.periodStart()).isEqualTo(LocalDate.of(2027, 3, 20));
            assertThat(fee.periodEnd()).isEqualTo(LocalDate.of(2027, 4, 20));
            assertThat(fee.payments().getFirst().paidAt()).isEqualTo(TODAY); // la plata entró hoy
        }

        @Test
        void siPagaAtrasadoArrancaDesdeElPago() {
            givenLastDueDate(LocalDate.of(2027, 3, 1));

            assertThat(service.create(MEMBER_ID, cash(1, null, null)).getFirst().periodStart()).isEqualTo(TODAY);
        }

        @Test
        void adelantadoGeneraUnaCuotaPagadaPorMes() {
            List<FeeResponse> fees = service.create(MEMBER_ID, cash(3, null, null));

            assertThat(fees).extracting(FeeResponse::periodEnd).containsExactly(
                    LocalDate.of(2027, 4, 15), LocalDate.of(2027, 5, 15), LocalDate.of(2027, 6, 15));
            assertThat(fees).extracting(FeeResponse::status).containsOnly(FeeStatus.PAID);
        }

        @Test
        void adelantadoIncompletoDejaElSaldoEnLaUltimaCuota() {
            List<FeeResponse> fees = service.create(MEMBER_ID, cash(3, "120000", null));

            assertThat(fees).extracting(FeeResponse::status)
                    .containsExactly(FeeStatus.PAID, FeeStatus.PAID, FeeStatus.PARTIAL);
            assertThat(fees.getLast().balance()).isEqualByComparingTo("45000");
        }

        @Test
        void rechazaMesesSinNadaPagado() {
            assertThatThrownBy(() -> service.create(MEMBER_ID, cash(3, "110000", null)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("más de $110.000");
            verify(feeRepository, never()).saveAll(anyIterable());
        }

        @Test
        void rechazaUnMontoMayorAlTotal() {
            assertThatThrownBy(() -> service.create(MEMBER_ID, cash(1, "55000.01", null)))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("($55.000)");
            verify(feeRepository, never()).saveAll(anyIterable());
        }

        @Test
        void usaElPrecioDelDiaDelPago() {
            LocalDate paidAt = LocalDate.of(2027, 2, 27);
            when(priceService.currentAmount(PaymentMethod.CASH, paidAt)).thenReturn(new BigDecimal("50000.00"));

            FeeResponse fee = service.create(MEMBER_ID, cash(1, null, paidAt)).getFirst();

            assertThat(fee.amountDue()).isEqualByComparingTo("50000");
            assertThat(fee.periodStart()).isEqualTo(paidAt);
        }

        @Test
        void rechazaUnaFechaFutura() {
            assertThatThrownBy(() -> service.create(MEMBER_ID, cash(1, null, TODAY.plusDays(1))))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("futura");
        }

        @Test
        void socioInexistenteODadoDeBaja() {
            assertThatThrownBy(() -> service.create(99L, cash(1, null, null)))
                    .isInstanceOf(ResourceNotFoundException.class);
            verifyNoInteractions(feeRepository, priceService);
        }
    }

    @Nested
    class AddPayment {

        private PaymentRequest transfer(String amount) {
            return new PaymentRequest(PaymentMethod.TRANSFER, new BigDecimal(amount), null);
        }

        private void givenFeeWithPayment(String amount) {
            Fee fee = feeStarting(TODAY);
            fee.addPayment(new BigDecimal(amount), PaymentMethod.CASH, TODAY);
            when(feeRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(fee));
        }

        @Test
        void completaElSaldoConOtroMedioDePago() {
            givenFeeWithPayment("20000.00");

            FeeResponse fee = service.addPayment(5L, transfer("35000"));

            assertThat(fee.status()).isEqualTo(FeeStatus.PAID);
            assertThat(fee.payments()).extracting(PaymentResponse::paymentMethod)
                    .containsExactly(PaymentMethod.CASH, PaymentMethod.TRANSFER);
        }

        @Test
        void rechazaSiYaEstaPagada() {
            givenFeeWithPayment("55000.00");

            assertThatThrownBy(() -> service.addPayment(5L, transfer("1000")))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("ya está pagada");
        }

        @Test
        void cuotaInexistente() {
            assertThatThrownBy(() -> service.addPayment(99L, transfer("1000")))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Test
    void anularUnPagoInexistente() {
        assertThatThrownBy(() -> service.voidPayment(99L, new VoidPaymentRequest("Error")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void historialDeUnSocioInexistente() {
        assertThatThrownBy(() -> service.history(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
