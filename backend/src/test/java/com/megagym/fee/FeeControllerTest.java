package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.megagym.security.SecurityConfig;
import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.price.PaymentMethod;

/** Capa web de cuotas y pagos: rutas, códigos HTTP y validaciones, con el service simulado. */
@WebMvcTest(FeeController.class)
@Import(SecurityConfig.class) // @WebMvcTest no carga las @Configuration: sin esto aplica la seguridad por defecto de Spring Boot
@WithMockUser(roles = "ADMIN") // las requests llegan como un usuario logueado (sin pasar por el JWT)
class FeeControllerTest {

    @Autowired
    private MockMvcTester mvc;

    /** Lo pide SecurityConfig para revisar que el usuario del token siga activo. */
    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private FeeService feeService;

    private static FeeResponse partialFee() {
        LocalDate start = LocalDate.of(2027, 3, 15);
        PaymentResponse payment = new PaymentResponse(9L, start, new BigDecimal("20000.00"),
                PaymentMethod.CASH, "Efectivo", false, null, "admin", Instant.now());
        return new FeeResponse(5L, 1L, start, start.plusMonths(1), new BigDecimal("55000.00"),
                new BigDecimal("20000.00"), new BigDecimal("35000.00"), PaymentMethod.CASH, "Efectivo",
                FeeStatus.PARTIAL, List.of(payment), Instant.now());
    }

    private MvcTestResult post(String uri, String body) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    @Test
    void historialDevuelveLasCuotasConSusPagos() {
        when(feeService.history(1L)).thenReturn(List.of(partialFee()));

        var result = mvc.get().uri("/api/members/1/fees").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$[0].periodEnd").isEqualTo("2027-04-15");
        assertThat(result).bodyJson().extractingPath("$[0].status").isEqualTo("PARTIAL");
        assertThat(result).bodyJson().extractingPath("$[0].balance").isEqualTo(35000.00);
        assertThat(result).bodyJson().extractingPath("$[0].payments[0].id").isEqualTo(9);
    }

    @Test
    void laVistaPreviaLeeLosParametrosDeLaUrl() {
        when(feeService.preview(1L, new FeePreviewRequest(PaymentMethod.TRANSFER, 2, LocalDate.of(2027, 3, 15))))
                .thenReturn(new FeePreviewResponse(LocalDate.of(2027, 3, 15), LocalDate.of(2027, 5, 15),
                        new BigDecimal("120000.00")));

        var result = mvc.get().uri("/api/members/1/fees/preview?paymentMethod=TRANSFER&months=2&paidAt=2027-03-15")
                .exchange();

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.periodEnd").isEqualTo("2027-05-15");
    }

    @Test
    void laVistaPreviaValidaLosParametros() {
        var result = mvc.get().uri("/api/members/1/fees/preview?paymentMethod=CASH&months=13").exchange();

        assertThat(result).hasStatus(400).bodyJson()
                .extractingPath("$.errors.months").isEqualTo("Se pueden pagar hasta 12 meses juntos");
    }

    @Test
    void crearDevuelve201YPasaLosDatosAlService() {
        when(feeService.create(any(), any())).thenReturn(List.of(partialFee()));

        var result = post("/api/members/1/fees", """
                { "paymentMethod": "CASH", "months": 1, "amount": 20000, "paidAt": "2027-03-15" }
                """);

        assertThat(result).hasStatus(201).hasHeader("Location", "http://localhost/api/members/1/fees");
        verify(feeService).create(1L, new FeeRequest(
                PaymentMethod.CASH, 1, new BigDecimal("20000"), LocalDate.of(2027, 3, 15)));
    }

    @ParameterizedTest(name = "{0} -> error en {1}")
    @CsvSource(delimiter = '|', textBlock = """
            { "months": 1 }                                  | paymentMethod | El medio de pago es obligatorio
            { "paymentMethod": "CASH", "months": 0 }         | months        | La cantidad de meses tiene que ser al menos 1
            { "paymentMethod": "CASH", "months": 13 }        | months        | Se pueden pagar hasta 12 meses juntos
            { "paymentMethod": "CASH", "amount": 0 }         | amount        | El monto tiene que ser mayor a cero
            { "paymentMethod": "CASH", "amount": 100.555 }   | amount        | El monto puede tener hasta 10 cifras y 2 decimales
            """)
    void crearConDatosInvalidosDevuelve400(String body, String field, String message) {
        var result = post("/api/members/1/fees", body);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors." + field).isEqualTo(message);
        verifyNoInteractions(feeService);
    }

    @Test
    void crearParaUnSocioInexistenteDevuelve404() {
        when(feeService.create(eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("No existe un socio activo con id 99."));

        assertThat(post("/api/members/99/fees", "{ \"paymentMethod\": \"CASH\" }")).hasStatus(404);
    }

    @Test
    void pagarSaldoDevuelve201() {
        when(feeService.addPayment(eq(5L), any())).thenReturn(partialFee());

        assertThat(post("/api/fees/5/payments", "{ \"paymentMethod\": \"TRANSFER\", \"amount\": 10000 }"))
                .hasStatus(201).bodyJson().extractingPath("$.id").isEqualTo(5);
    }

    @Test
    void pagarSaldoSinMontoDevuelve400() {
        var result = post("/api/fees/5/payments", "{ \"paymentMethod\": \"CASH\" }");

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors.amount").isEqualTo("El monto es obligatorio");
    }

    @Test
    void anularDevuelve200() {
        when(feeService.voidPayment(9L, new VoidPaymentRequest("Error"))).thenReturn(partialFee());

        assertThat(post("/api/payments/9/void", "{ \"reason\": \"Error\" }")).hasStatusOk();
    }

    @Test
    void anularSinMotivoDevuelve400() {
        var result = post("/api/payments/9/void", "{ \"reason\": \" \" }");

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors.reason").isEqualTo("Indicá el motivo de la anulación");
        verifyNoInteractions(feeService);
    }

    @Test
    void unaReglaDeNegocioDevuelve400ConElMensaje() {
        when(feeService.voidPayment(any(), any())).thenThrow(new BusinessRuleException("El pago ya estaba anulado."));

        assertThat(post("/api/payments/9/void", "{ \"reason\": \"Error\" }"))
                .hasStatus(400).bodyJson().extractingPath("$.detail").isEqualTo("El pago ya estaba anulado.");
    }
}
