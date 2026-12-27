package com.megagym.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;

/** Recordatorios con la aplicación completa, del JSON a PostgreSQL y vuelta. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser
class ReminderApiTest {

    @Autowired
    private MockMvcTester mvc;

    private MvcTestResult post(String uri, String body) {
        return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    @Test
    void recordarUnSaldoPendiente() throws Exception {
        Object memberId = JsonPath.read(post("/api/members", """
                { "firstName": "Ana", "lastName": "Gómez", "phone": "11 3060-1712", "dni": "28999113" }
                """).getResponse().getContentAsString(), "$.id");
        post("/api/members/" + memberId + "/fees", """
                { "paymentMethod": "CASH", "amount": 20000 }
                """);

        var sent = post("/api/reminders", "{ \"memberId\": " + memberId + ", \"type\": \"BALANCE\" }");
        assertThat(sent).hasStatus(201).bodyJson().extractingPath("$.link").asString()
                .startsWith("https://wa.me/5491130601712?text=%C2%A1Hola%20Ana");

        assertThat(mvc.get().uri("/api/members/" + memberId + "/reminders").exchange()).hasStatusOk()
                .bodyJson().extractingPath("$[1].sentToday").isEqualTo(true);
        assertThat(mvc.get().uri("/api/reminders/today").exchange()).hasStatusOk();
    }

    @Test
    void losErroresTienenSuCodigo() {
        var invalid = post("/api/reminders", "{}");
        assertThat(invalid).hasStatus(400).bodyJson()
                .extractingPath("$.errors.type").isEqualTo("El tipo de recordatorio es obligatorio");
        assertThat(post("/api/reminders", "{ \"memberId\": 999999, \"type\": \"DUE\" }")).hasStatus(404);
    }
}
