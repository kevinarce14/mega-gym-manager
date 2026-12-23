package com.megagym.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;

/**
 * El flujo completo contra PostgreSQL real: el admin lo crea AdminInitializer con los datos de
 * src/test/resources/application.properties, se inicia sesión y se usa el token.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthApiTest {

    @Autowired
    private MockMvcTester mvc;

    private MvcTestResult login(String username, String password) {
        return mvc.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{ \"username\": \"%s\", \"password\": \"%s\" }".formatted(username, password))
                .exchange();
    }

    @Test
    void loginYUsoDelToken() throws Exception {
        var login = login("ADMIN", "clave-de-test"); // el usuario no distingue mayúsculas
        assertThat(login).hasStatusOk();
        String token = JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");

        var members = mvc.get().uri("/api/members").header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
        assertThat(members).hasStatusOk();

        var me = mvc.get().uri("/api/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token).exchange();
        assertThat(me).bodyJson().extractingPath("$.username").isEqualTo("admin");
        assertThat(me).bodyJson().extractingPath("$.roles[0]").isEqualTo("ADMIN");
    }

    @Test
    void contraseniaIncorrectaOUsuarioInexistenteDevuelven401() {
        assertThat(login("admin", "clave-equivocada")).hasStatus(401);
        assertThat(login("nadie", "clave-de-test")).hasStatus(401);
    }

    @Test
    void laApiEstaCerradaSinToken() {
        assertThat(mvc.get().uri("/api/members").exchange()).hasStatus(401);
    }

    @Test
    void elHealthYSwaggerSonPublicos() {
        assertThat(mvc.get().uri("/api/health").exchange()).hasStatusOk();

        var docs = mvc.get().uri("/v3/api-docs").exchange();
        assertThat(docs).hasStatusOk();
        assertThat(docs).bodyJson().extractingPath("$.components.securitySchemes.bearerAuth.scheme").isEqualTo("bearer");
    }

    @Test
    void despuesDeCincoFallosElUsuarioQuedaBloqueado() {
        // Otro usuario para no bloquear al admin que usan los demás tests de esta clase.
        for (int i = 0; i < 5; i++) {
            assertThat(login("intruso", "clave-" + i)).hasStatus(401);
        }

        assertThat(login("intruso", "clave-5")).hasStatus(429).containsHeader(HttpHeaders.RETRY_AFTER);
        assertThat(login("admin", "clave-de-test")).hasStatusOk();
    }
}
