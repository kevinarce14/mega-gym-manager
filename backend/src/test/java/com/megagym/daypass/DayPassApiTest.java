package com.megagym.daypass;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.TestcontainersConfiguration;
import com.megagym.price.PaymentMethod;

/** Pagos por día con la aplicación completa. Cada test se deshace al terminar (@Transactional). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
@Transactional
class DayPassApiTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private DayPassRepository repository;

    @Autowired
    private Clock clock;

    private MvcTestResult post(String path, String body) {
        return mvc.post().uri("/api/day-passes" + path).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private MvcTestResult get(String path) {
        return mvc.get().uri("/api/day-passes" + path).exchange();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CASH", "MERCADO_PAGO", "TRANSFER"})
    void sinMontoNiFechaCobraElPrecioDelDiaHoy(String method) {
        var result = post("", "{\"paymentMethod\": \"%s\"}".formatted(method));

        assertThat(result).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                { "amount": 10000.00, "paidAt": "%s", "paymentMethodLabel": "%s", "voided": false }
                """.formatted(today(), PaymentMethod.valueOf(method).label()));
    }

    @Test
    void sePuedeCobrarOtroMonto() {
        assertThat(post("", "{\"paymentMethod\": \"CASH\", \"amount\": 8000}")).hasStatus(201)
                .bodyJson().extractingPath("$.amount").isEqualTo(8000.00);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"paymentMethod\": \"CASH\", \"amount\": 0}",
            "{\"paymentMethod\": \"CASH\", \"amount\": 10.001}",
            "{\"paymentMethod\": \"CASH\", \"paidAt\": \"2999-01-01\"}"})
    void rechazaDatosInvalidos(String body) {
        assertThat(post("", body)).hasStatus(400);
    }

    @Test
    void anularPideMotivoYSePuedeUnaSolaVez() {
        Long id = repository.save(new DayPass(PaymentMethod.CASH, new BigDecimal("10000.00"), today())).getId();
        String path = "/" + id + "/void";

        assertThat(post(path, "{\"reason\": \" \"}")).hasStatus(400);
        assertThat(post(path, "{\"reason\": \"Lo cargué dos veces\"}")).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("{ \"voided\": true, \"voidReason\": \"Lo cargué dos veces\" }");
        assertThat(post(path, "{\"reason\": \"Otra vez\"}")).hasStatus(400);
        assertThat(post("/999999/void", "{\"reason\": \"No existe\"}")).hasStatus(404);
    }

    @Test
    void unPrecioNuevoRigeDesdeHoyYNoCambiaLoYaCobrado() {
        DayPass before = repository.save(new DayPass(PaymentMethod.CASH, new BigDecimal("10000.00"), today()));

        assertThat(post("/prices", "{\"amount\": 12000}")).hasStatus(201);

        assertThat(get("/price")).hasStatusOk().bodyJson().extractingPath("$.amount").isEqualTo(12000.00);
        assertThat(get("/prices")).hasStatusOk().bodyJson().extractingPath("$[*].amount").asArray()
                .containsExactly(12000.00, 10000.00);
        assertThat(repository.findById(before.getId()).orElseThrow().getAmount()).isEqualByComparingTo("10000");
    }

    @Test
    void unPrecioAFuturoTodaviaNoRige() {
        assertThat(post("/prices", "{\"amount\": 12000, \"validFrom\": \"%s\"}".formatted(today().plusDays(1))))
                .hasStatus(201);

        assertThat(get("/price")).bodyJson().extractingPath("$.amount").isEqualTo(10000.00);
    }

    @Test
    void elPrecioNoPuedeRegirDesdeUnaFechaPasada() {
        assertThat(post("/prices", "{\"amount\": 12000, \"validFrom\": \"%s\"}".formatted(today().minusDays(1))))
                .hasStatus(400);
    }

    @Test
    @WithAnonymousUser
    void sinSesionNoSePuedeUsar() {
        assertThat(get("/price")).hasStatus(401);
        assertThat(post("", "{\"paymentMethod\": \"CASH\"}")).hasStatus(401);
    }
}
