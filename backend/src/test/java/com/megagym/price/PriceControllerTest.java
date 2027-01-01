package com.megagym.price;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.megagym.security.SecurityConfig;
import com.megagym.common.exception.BusinessRuleException;

@WebMvcTest(PriceController.class)
@Import(SecurityConfig.class) // @WebMvcTest no carga las @Configuration: sin esto aplica la seguridad por defecto de Spring Boot
@WithMockUser(roles = "ADMIN") // las requests llegan como un usuario logueado (sin pasar por el JWT)
class PriceControllerTest {

    @Autowired
    private MockMvcTester mvc;

    /** Lo pide SecurityConfig para revisar que el usuario del token siga activo. */
    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private PriceService priceService;

    private static PriceResponse price(PaymentMethod method, String amount) {
        return new PriceResponse(1L, method, method.label(), new BigDecimal(amount),
                LocalDate.of(2026, 12, 1), Instant.now());
    }

    @Test
    void listaLosPreciosVigentes() {
        when(priceService.currentPrices()).thenReturn(List.of(
                price(PaymentMethod.CASH, "55000.00"), price(PaymentMethod.TRANSFER, "60000.00")));

        var result = mvc.get().uri("/api/prices");

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$[0].paymentMethod").isEqualTo("CASH");
        assertThat(result).bodyJson().extractingPath("$[0].paymentMethodLabel").isEqualTo("Efectivo");
        assertThat(result).bodyJson().extractingPath("$[1].amount").isEqualTo(60000.00);
    }

    @Test
    void crearDevuelve201() {
        when(priceService.create(any())).thenReturn(price(PaymentMethod.CASH, "58000.00"));

        var result = mvc.post().uri("/api/prices").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "paymentMethod": "CASH", "amount": 58000 }
                        """);

        assertThat(result).hasStatus(201).hasHeader("Location", "http://localhost/api/prices/history");
    }

    @Test
    void crearConMontoInvalidoDevuelve400ConErroresPorCampo() {
        var result = mvc.post().uri("/api/prices").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "amount": -10.555 }
                        """);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors.paymentMethod")
                .isEqualTo("El medio de pago es obligatorio");
        assertThat(result).bodyJson().extractingPath("$.errors.amount").isNotNull();
        verifyNoInteractions(priceService);
    }

    @Test
    void medioDePagoInexistenteDevuelve400() {
        var result = mvc.post().uri("/api/prices").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "paymentMethod": "BITCOIN", "amount": 1000 }
                        """);

        assertThat(result).hasStatus(400);
        verifyNoInteractions(priceService);
    }

    @Test
    void fechaPasadaDevuelve400ConElMensajeDelService() {
        when(priceService.create(any()))
                .thenThrow(new BusinessRuleException("El precio nuevo no puede regir desde una fecha pasada."));

        var result = mvc.post().uri("/api/prices").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "paymentMethod": "CASH", "amount": 50000, "validFrom": "2020-01-01" }
                        """);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("El precio nuevo no puede regir desde una fecha pasada.");
    }
}
