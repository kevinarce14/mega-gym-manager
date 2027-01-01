package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;

/** La aplicación completa, del JSON a PostgreSQL y vuelta: nada está simulado. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN") // las requests llegan como un usuario logueado (sin pasar por el JWT)
class FeeApiTest {

    @Autowired
    private MockMvcTester mvc;

    private MvcTestResult post(String uri, String body) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private static Object read(MvcTestResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(), path);
    }

    @Test
    void pagoParcialSaldoYAnulacion() throws Exception {
        Object memberId = read(post("/api/members", """
                { "firstName": "Ana", "lastName": "Gómez", "phone": "11 3060-1712", "dni": "28999112" }
                """), "$.id");

        var created = post("/api/members/" + memberId + "/fees", """
                { "paymentMethod": "CASH", "amount": 20000 }
                """);
        assertThat(created).hasStatus(201).bodyJson().extractingPath("$[0].status").isEqualTo("PARTIAL");

        var paid = post("/api/fees/" + read(created, "$[0].id") + "/payments", """
                { "paymentMethod": "TRANSFER", "amount": 35000 }
                """);
        assertThat(paid).hasStatus(201).bodyJson().extractingPath("$.status").isEqualTo("PAID");

        var voided = post("/api/payments/" + read(paid, "$.payments[1].id") + "/void", """
                { "reason": "No llegó la transferencia" }
                """);
        assertThat(voided).hasStatusOk().bodyJson().extractingPath("$.balance").isEqualTo(35000.00);

        var history = mvc.get().uri("/api/members/" + memberId + "/fees").exchange();
        assertThat(history).hasStatusOk().bodyJson()
                .extractingPath("$[0].payments[1].voidReason").isEqualTo("No llegó la transferencia");
    }

    @Test
    void unSocioQueVuelveSeReactivaConSuHistorial() throws Exception {
        String body = """
                { "firstName": "Eva", "lastName": "Sosa", "phone": "11 3060-1712", "dni": "28999111" }
                """;
        Object memberId = read(post("/api/members", body), "$.id");
        post("/api/members/" + memberId + "/fees", """
                { "paymentMethod": "CASH" }
                """);
        assertThat(mvc.delete().uri("/api/members/" + memberId).exchange()).hasStatus(204);

        var rejected = post("/api/members", body);
        assertThat(rejected).hasStatus(409);
        assertThat(read(rejected, "$.inactiveMemberId")).isEqualTo(memberId);

        assertThat(post("/api/members/" + memberId + "/reactivate", "")).hasStatusOk()
                .bodyJson().extractingPath("$.active").isEqualTo(true);
        assertThat(mvc.get().uri("/api/members/" + memberId + "/fees").exchange()).hasStatusOk()
                .bodyJson().extractingPath("$.length()").isEqualTo(1);
    }

    @Test
    void swaggerDocumentaLosEndpointsNuevos() {
        assertThat(mvc.get().uri("/v3/api-docs").exchange()).hasStatusOk().bodyText()
                .contains("/api/members/{memberId}/fees", "/api/fees/{feeId}/payments",
                        "/api/payments/{paymentId}/void");
    }
}
