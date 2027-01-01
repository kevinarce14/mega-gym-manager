package com.megagym.settings;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;

/** Configuración con la aplicación completa. Cada test se deshace al terminar (@Transactional). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
@Transactional
class SettingsApiTest {

    @Autowired
    private MockMvcTester mvc;

    private MvcTestResult get(String uri) {
        return mvc.get().uri(uri).exchange();
    }

    /** Guarda la configuración actual con un campo cambiado. */
    private MvcTestResult putWith(String field, Object value) throws Exception {
        String current = get("/api/settings").getResponse().getContentAsString();
        String changed = JsonPath.parse(current).set("$." + field, value).jsonString();
        return mvc.put().uri("/api/settings").contentType(MediaType.APPLICATION_JSON).content(changed).exchange();
    }

    @Test
    void traeLosValoresIniciales() {
        assertThat(get("/api/settings")).hasStatusOk().bodyJson().isLenientlyEqualTo("""
                { "gymName": "MEGA GYM", "dueSoonDays": 3, "inactiveAfterMonths": 2, "reminderBeforeDays": 3,
                  "reminderOverdueAfterDays": 3, "reminderOverdueUntilDays": 10,
                  "dueMessage": "¡Hola {nombre}! Hoy vence tu cuota de {gimnasio}. ¡Te esperamos!" }
                """);
    }

    @Test
    void unCambioRigeAlInstanteEnEstadosYMensajes() throws Exception {
        var created = mvc.post().uri("/api/members").contentType(MediaType.APPLICATION_JSON).content("""
                { "firstName": "Ana", "lastName": "Gómez", "phone": "11 3060-1712", "dni": "28999114", "joinedAt": "2020-01-01" }
                """).exchange();
        Object id = JsonPath.read(created.getResponse().getContentAsString(), "$.id");
        mvc.post().uri("/api/members/" + id + "/fees").contentType(MediaType.APPLICATION_JSON)
                .content("{ \"paymentMethod\": \"CASH\", \"amount\": 20000 }").exchange();

        assertThat(putWith("gymName", "  Otro Gym ")).hasStatusOk().bodyJson()
                .extractingPath("$.gymName").isEqualTo("Otro Gym");
        assertThat(putWith("balanceMessage", "{nombre}, debés ${saldo} en {gimnasio}")).hasStatusOk();

        assertThat(get("/api/members/" + id + "/reminders")).bodyJson()
                .extractingPath("$[0].message").isEqualTo("Ana, debés $35.000 en Otro Gym");
    }

    @ParameterizedTest(name = "{0} = {1}")
    @CsvSource(delimiter = '|', textBlock = """
            gymName             | ' '             | El nombre del gimnasio es obligatorio
            dueSoonDays         | 16              | Tiene que ser 15 o menos
            inactiveAfterMonths | 0               | Tiene que ser 1 o más
            reminderBeforeDays  |                 | Este valor es obligatorio
            beforeMessage       | ' '             | El mensaje no puede quedar vacío
            dueMessage          | Hola {nombr}    | Revisá las llaves: solo se pueden usar {nombre}, {fecha}, {gimnasio} y {saldo}
            overdueMessage      | Hola {nombre    | Revisá las llaves: solo se pueden usar {nombre}, {fecha}, {gimnasio} y {saldo}
            """)
    void rechazaValoresInvalidos(String field, String value, String message) throws Exception {
        assertThat(putWith(field, value)).hasStatus(400).bodyJson()
                .extractingPath("$.errors." + field).isEqualTo(message);
    }

    @Test
    void rechazaUnRangoInvertido() throws Exception {
        assertThat(putWith("reminderOverdueUntilDays", 2)).hasStatus(400).bodyJson()
                .extractingPath("$.detail").asString().contains("no puede dejar de sugerirse antes de empezar");
    }
}
