package com.megagym.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;
import com.megagym.TestcontainersConfiguration;
import com.megagym.auth.GoogleAccount;
import com.megagym.auth.GoogleTokenVerifier;
import com.megagym.auth.InvalidGoogleTokenException;
import com.megagym.common.SecretToken;

/** El alta de un empleado con la aplicación completa: el QR, Google (simulado), la aprobación y la baja. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class EmployeeApiTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    @BeforeEach
    void googleAccounts() {
        when(googleTokenVerifier.verify("juan")).thenReturn(new GoogleAccount("sub-juan", "juan@example.com"));
        when(googleTokenVerifier.verify("otro")).thenReturn(new GoogleAccount("sub-otro", "otro@example.com"));
        // La cuenta del dueño (application.properties de los tests). Mismo id que en AuthApiTest: comparten la base.
        when(googleTokenVerifier.verify("duenio")).thenReturn(new GoogleAccount("sub-1", "duenio@example.com"));
        when(googleTokenVerifier.verify("falsa")).thenThrow(new InvalidGoogleTokenException("firma incorrecta"));
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM employee_invitations");
        jdbc.update("DELETE FROM users WHERE role = 'EMPLOYEE'");
    }

    // ------------------------------------------------------------------------- pedidos

    private static String json(MvcTestResult result) throws Exception {
        return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private MvcTestResult asOwner(String method, String path, String body) {
        return mvc.method(org.springframework.http.HttpMethod.valueOf(method)).uri(path)
                .with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private String invite(String name) throws Exception {
        var result = asOwner("POST", "/api/employees/invitations", "{ \"name\": \"" + name + "\" }");
        assertThat(result).hasStatus(201);
        return JsonPath.read(json(result), "$.token");
    }

    private MvcTestResult open(String token) {
        return mvc.get().uri("/api/public/invitations/" + token).with(anonymous()).exchange();
    }

    private MvcTestResult accept(String token, String credential) {
        return mvc.post().uri("/api/public/invitations/" + token).with(anonymous())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"credential\": \"" + credential + "\" }").exchange();
    }

    private MvcTestResult logIn(String credential) {
        return mvc.post().uri("/api/auth/google").with(anonymous()).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"credential\": \"" + credential + "\" }").exchange();
    }

    private List<Map<String, Object>> employees() throws Exception {
        return JsonPath.read(json(asOwner("GET", "/api/employees", "")), "$");
    }

    private int registerJuan() throws Exception {
        var result = accept(invite("Juan Pérez"), "juan");
        assertThat(result).hasStatusOk();
        return JsonPath.read(json(result), "$.id");
    }

    // --------------------------------------------------------------------------- tests

    @Test
    void elRecorridoCompleto() throws Exception {
        String token = invite("  Juan   Pérez ");
        assertThat(open(token)).hasStatusOk().bodyJson().extractingPath("$.employeeName").isEqualTo("Juan Pérez");
        assertThat(accept(token, "juan")).hasStatusOk();

        // Pendiente: el dueño lo ve, pero todavía no puede entrar.
        assertThat(employees()).singleElement().satisfies(employee -> assertThat(employee)
                .containsEntry("name", "Juan Pérez")
                .containsEntry("email", "juan@example.com")
                .containsEntry("pending", true));
        assertThat(logIn("juan")).hasStatus(403).bodyJson().extractingPath("$.detail")
                .isEqualTo("Todavía falta que el dueño apruebe tu acceso.");

        int id = (int) employees().getFirst().get("id");
        assertThat(asOwner("POST", "/api/employees/" + id + "/approve", "")).hasStatusOk();
        var login = logIn("juan");
        assertThat(login).hasStatusOk();
        assertThat(login).bodyJson().extractingPath("$.role").isEqualTo("EMPLOYEE");
        assertThat(login).bodyJson().extractingPath("$.name").isEqualTo("Juan Pérez");
        String session = "Bearer " + JsonPath.<String>read(json(login), "$.accessToken");
        assertThat(mvc.get().uri("/api/members").header(HttpHeaders.AUTHORIZATION, session).exchange()).hasStatusOk();

        // Al quitarle el acceso se corta la sesión abierta y no puede volver a entrar.
        assertThat(asOwner("DELETE", "/api/employees/" + id, "")).hasStatus(204);
        assertThat(mvc.get().uri("/api/members").header(HttpHeaders.AUTHORIZATION, session).exchange()).hasStatus(401);
        assertThat(logIn("juan")).hasStatus(403).bodyJson().extractingPath("$.detail")
                .isEqualTo("Tu cuenta de Google no está habilitada en MEGA GYM.");
        assertThat(employees()).isEmpty();
    }

    @Test
    void quienPerdioElAccesoPuedeVolverConOtraInvitacion() throws Exception {
        int id = registerJuan();
        asOwner("DELETE", "/api/employees/" + id, "");
        // Con una pantalla vieja, aprobarlo no alcanza: tiene que pasar de nuevo por la invitación.
        assertThat(asOwner("POST", "/api/employees/" + id + "/approve", "")).hasStatus(400);

        assertThat(registerJuan()).isEqualTo(id); // el mismo usuario: conserva lo que había registrado
        assertThat(logIn("juan")).hasStatus(403);
        assertThat(asOwner("POST", "/api/employees/" + id + "/approve", "")).hasStatusOk();
        assertThat(logIn("juan")).hasStatusOk();
    }

    @Test
    void laInvitacionSirveUnaSolaVez() throws Exception {
        String token = invite("Juan");
        assertThat(accept(token, "juan")).hasStatusOk();

        assertThat(open(token)).hasStatus(404);
        assertThat(accept(token, "otro")).hasStatus(404);
        assertThat(employees()).hasSize(1);
    }

    @Test
    void laInvitacionVencidaOInventadaNoSirve() throws Exception {
        String token = invite("Juan");
        jdbc.update("UPDATE employee_invitations SET expires_at = now() - interval '1 second'");

        assertThat(open(token)).hasStatus(404);
        assertThat(accept(token, "juan")).hasStatus(404);
        assertThat(accept(SecretToken.generate(), "juan")).hasStatus(404);
        assertThat(accept("corto", "juan")).hasStatus(404);
        assertThat(employees()).isEmpty();
    }

    @Test
    void unaCuentaQueYaTieneAccesoNoGastaLaInvitacion() throws Exception {
        int id = registerJuan();
        asOwner("POST", "/api/employees/" + id + "/approve", "");
        String token = invite("Otro");

        assertThat(accept(token, "juan")).hasStatus(409);
        assertThat(accept(token, "duenio")).hasStatus(409); // el dueño no se convierte en empleado
        assertThat(accept(token, "falsa")).hasStatus(401);
        assertThat(accept(token, "otro")).hasStatusOk();

        assertThat(logIn("juan")).hasStatusOk();
        assertThat(logIn("duenio")).hasStatusOk().bodyJson().extractingPath("$.role").isEqualTo("ADMIN");
    }

    @Test
    void desdeEmpleadosNoSePuedeTocarAlDuenio() {
        Long admin = jdbc.queryForObject("SELECT id FROM users WHERE role = 'ADMIN' ORDER BY id LIMIT 1", Long.class);

        assertThat(asOwner("DELETE", "/api/employees/" + admin, "")).hasStatus(404);
        assertThat(asOwner("POST", "/api/employees/" + admin + "/approve", "")).hasStatus(404);
    }

    @Test
    void unEmpleadoNoPuedeEntrarConContrasenia() throws Exception {
        int id = registerJuan();
        asOwner("POST", "/api/employees/" + id + "/approve", "");

        var result = mvc.post().uri("/api/auth/login").with(anonymous()).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"username\": \"juan@example.com\", \"password\": \"cualquiera\" }").exchange();
        assertThat(result).hasStatus(401);
    }

    @Test
    void laBaseGuardaSoloElHashDelCodigo() throws Exception {
        String token = invite("Juan");

        String row = jdbc.queryForObject("SELECT i::text FROM employee_invitations i", String.class);
        assertThat(row).doesNotContain(token).contains(SecretToken.hash(token));
    }

    @Test
    void sinNombreNoSePuedeInvitar() {
        assertThat(asOwner("POST", "/api/employees/invitations", "{ \"name\": \" \" }")).hasStatus(400)
                .bodyJson().extractingPath("$.errors.name").isEqualTo("Escribí el nombre del empleado");
    }
}
