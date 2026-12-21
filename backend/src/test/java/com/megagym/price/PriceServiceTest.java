package com.megagym.price;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.megagym.common.exception.BusinessRuleException;

/** Test unitario de PriceService: repositorio simulado y reloj fijo en el 20/12/2026. */
@ExtendWith(MockitoExtension.class)
class PriceServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);

    @Mock
    private PriceRepository repository;

    private PriceService service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(ZonedDateTime.of(TODAY.atTime(10, 0), ZONE).toInstant(), ZONE);
        service = new PriceService(repository, fixedClock);
    }

    private void givenCurrentPrice(PaymentMethod method, String amount) {
        when(repository.findFirstByPaymentMethodAndValidFromLessThanEqualOrderByValidFromDescIdDesc(method, TODAY))
                .thenReturn(Optional.of(new Price(method, new BigDecimal(amount), LocalDate.of(2026, 12, 1))));
    }

    @Test
    void currentPricesDevuelveUnPrecioPorMedioDePagoEnOrden() {
        givenCurrentPrice(PaymentMethod.CASH, "55000.00");
        givenCurrentPrice(PaymentMethod.TRANSFER, "60000.00");
        givenCurrentPrice(PaymentMethod.MERCADO_PAGO, "60000.00");

        List<PriceResponse> prices = service.currentPrices();

        assertThat(prices).extracting(PriceResponse::paymentMethod)
                .containsExactly(PaymentMethod.CASH, PaymentMethod.TRANSFER, PaymentMethod.MERCADO_PAGO);
        assertThat(prices.getFirst().amount()).isEqualByComparingTo("55000");
        assertThat(prices.getFirst().paymentMethodLabel()).isEqualTo("Efectivo");
    }

    @Test
    void currentAmountDevuelveElMontoVigente() {
        givenCurrentPrice(PaymentMethod.TRANSFER, "60000.00");

        assertThat(service.currentAmount(PaymentMethod.TRANSFER, TODAY)).isEqualByComparingTo("60000");
    }

    @Test
    void sinPrecioCargadoLanzaErrorEnEspanol() {
        when(repository.findFirstByPaymentMethodAndValidFromLessThanEqualOrderByValidFromDescIdDesc(
                PaymentMethod.MERCADO_PAGO, TODAY)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.currentAmount(PaymentMethod.MERCADO_PAGO, TODAY))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Mercado Pago");
    }

    @Test
    void createSinFechaRigeDesdeHoyYNormalizaLosDecimales() {
        when(repository.save(any(Price.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PriceResponse created = service.create(new PriceRequest(PaymentMethod.CASH, new BigDecimal("58000"), null));

        assertThat(created.validFrom()).isEqualTo(TODAY);
        assertThat(created.amount()).isEqualTo(new BigDecimal("58000.00")); // isEqualTo compara también la escala
    }

    @Test
    void createAceptaUnAumentoAFuturo() {
        when(repository.save(any(Price.class))).thenAnswer(invocation -> invocation.getArgument(0));
        LocalDate firstOfJanuary = LocalDate.of(2027, 1, 1);

        PriceResponse created = service.create(
                new PriceRequest(PaymentMethod.TRANSFER, new BigDecimal("65000.50"), firstOfJanuary));

        assertThat(created.validFrom()).isEqualTo(firstOfJanuary);
        assertThat(created.amount()).isEqualTo(new BigDecimal("65000.50"));
    }

    @Test
    void createRechazaUnaFechaPasada() {
        PriceRequest request = new PriceRequest(PaymentMethod.CASH, new BigDecimal("50000"), TODAY.minusDays(1));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("fecha pasada");
        verify(repository, never()).save(any());
    }

    @Test
    void historyDelegaEnElRepositorio() {
        when(repository.findAllByOrderByValidFromDescIdDesc()).thenReturn(List.of(
                new Price(PaymentMethod.CASH, new BigDecimal("60000.00"), LocalDate.of(2027, 1, 1)),
                new Price(PaymentMethod.CASH, new BigDecimal("55000.00"), LocalDate.of(2026, 12, 1))));

        assertThat(service.history()).extracting(PriceResponse::validFrom)
                .containsExactly(LocalDate.of(2027, 1, 1), LocalDate.of(2026, 12, 1));
        verify(repository).findAllByOrderByValidFromDescIdDesc();
        verify(repository, never()).findFirstByPaymentMethodAndValidFromLessThanEqualOrderByValidFromDescIdDesc(
                eq(PaymentMethod.CASH), any());
    }
}
