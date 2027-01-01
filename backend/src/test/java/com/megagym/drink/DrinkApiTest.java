package com.megagym.drink;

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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.TestcontainersConfiguration;
import com.megagym.price.PaymentMethod;

/** Bebidas con la aplicación completa. Cada test se deshace al terminar (@Transactional). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
@Transactional
class DrinkApiTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private DrinkRepository drinkRepository;

    @Autowired
    private DrinkSaleRepository saleRepository;

    @Autowired
    private Clock clock;

    private MvcTestResult send(HttpMethod method, String path, String body) {
        return mvc.method(method).uri("/api" + path).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private MvcTestResult post(String path, String body) {
        return send(HttpMethod.POST, path, body);
    }

    private Drink smallWater() {
        return drinkRepository.findByNameIgnoreCase("agua chica").orElseThrow();
    }

    @Test
    void laListaArrancaConLasTresBebidasDeCesar() {
        assertThat(mvc.get().uri("/api/drinks")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                [ { "name": "Powerade 1,5 L", "price": 3500.00 },
                  { "name": "Agua grande", "price": 3500.00 },
                  { "name": "Agua chica", "price": 2000.00 } ]
                """);
    }

    @Test
    void venderVariasMultiplicaElPrecio() {
        assertThat(post("/drink-sales", """
                { "paymentMethod": "MERCADO_PAGO", "drinkId": %d, "quantity": 3 }""".formatted(smallWater().getId())))
                .hasStatus(201).bodyJson().isLenientlyEqualTo("""
                        { "drinkName": "Agua chica", "quantity": 3, "amount": 6000.00, "soldAt": "%s",
                          "paymentMethodLabel": "Mercado Pago", "voided": false }
                        """.formatted(LocalDate.now(clock)));
    }

    @Test
    void otraSeVendeConElMontoEscrito() {
        assertThat(post("/drink-sales", "{\"paymentMethod\": \"CASH\", \"amount\": 2800}")).hasStatus(201)
                .bodyJson().isLenientlyEqualTo("{ \"drinkName\": \"Otra\", \"quantity\": 1, \"amount\": 2800.00 }");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"paymentMethod\": \"CASH\"}",
            "{\"paymentMethod\": \"CASH\", \"drinkId\": 1, \"amount\": 100}",
            "{\"paymentMethod\": \"CASH\", \"drinkId\": 1, \"quantity\": 0}",
            "{\"paymentMethod\": \"CASH\", \"drinkId\": 1, \"quantity\": 51}",
            "{\"paymentMethod\": \"CASH\", \"amount\": 0}",
            "{\"paymentMethod\": \"CASH\", \"amount\": 100, \"soldAt\": \"2999-01-01\"}",
            "{\"amount\": 100}"})
    void rechazaVentasInvalidas(String body) {
        assertThat(post("/drink-sales", body)).hasStatus(400);
    }

    @Test
    void cambiarOQuitarUnaBebidaNoTocaLoVendido() {
        Drink drink = smallWater();
        DrinkSale sale = saleRepository.save(new DrinkSale(drink.getName(), 1, drink.getPrice(),
                PaymentMethod.CASH, LocalDate.now(clock)));
        String path = "/drinks/" + drink.getId();

        assertThat(send(HttpMethod.PUT, path, "{\"name\": \" Agua 500 \", \"price\": 2500}")).hasStatusOk()
                .bodyJson().isLenientlyEqualTo("{ \"name\": \"Agua 500\", \"price\": 2500.00 }");
        assertThat(mvc.delete().uri("/api" + path)).hasStatus(204);
        assertThat(mvc.delete().uri("/api" + path)).hasStatus(404);

        assertThat(sale.getDrinkName()).isEqualTo("Agua chica");
        assertThat(sale.getAmount()).isEqualByComparingTo(new BigDecimal("2000"));
        assertThat(drinkRepository.findAllByOrderById()).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"AGUA GRANDE", " agua grande ", "otra"})
    void noSeRepitenNombres(String name) {
        String body = "{\"name\": \"%s\", \"price\": 1000}".formatted(name);

        assertThat(post("/drinks", body)).hasStatus(409);
        assertThat(send(HttpMethod.PUT, "/drinks/" + smallWater().getId(), body)).hasStatus(409);
    }

    @Test
    void sePuedeCambiarSoloElPrecio() {
        assertThat(send(HttpMethod.PUT, "/drinks/" + smallWater().getId(), "{\"name\": \"Agua chica\", \"price\": 2200}"))
                .hasStatusOk().bodyJson().extractingPath("$.price").isEqualTo(2200.00);
    }

    @Test
    void anularPideMotivoYSePuedeUnaSolaVez() {
        Long id = saleRepository.save(new DrinkSale("Agua chica", 1, new BigDecimal("2000.00"),
                PaymentMethod.CASH, LocalDate.now(clock))).getId();
        String path = "/drink-sales/" + id + "/void";

        assertThat(post(path, "{\"reason\": \" \"}")).hasStatus(400);
        assertThat(post(path, "{\"reason\": \"Era otra\"}")).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("{ \"voided\": true, \"voidReason\": \"Era otra\" }");
        assertThat(post(path, "{\"reason\": \"Otra vez\"}")).hasStatus(400);
        assertThat(post("/drink-sales/999999/void", "{\"reason\": \"No existe\"}")).hasStatus(404);
    }

    @Test
    @WithAnonymousUser
    void sinSesionNoSePuedeUsar() {
        assertThat(mvc.get().uri("/api/drinks")).hasStatus(401);
        assertThat(post("/drink-sales", "{\"paymentMethod\": \"CASH\", \"amount\": 100}")).hasStatus(401);
    }
}
