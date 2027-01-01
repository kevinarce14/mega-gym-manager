package com.megagym.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.megagym.TestcontainersConfiguration;
import com.megagym.user.AppUser;
import com.megagym.user.Role;
import com.megagym.user.UserRepository;

/**
 * Qué puede hacer cada rol (sección 5.9 de CLAUDE.md), con la aplicación completa.
 *
 * Recorre TODOS los endpoints que existen. Si se agrega uno nuevo, queda solo para el dueño; para abrirlo a
 * los empleados hay que sumarlo en SecurityConfig y también en la lista de acá.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RolePermissionsTest {

    private static final Set<String> PUBLIC = Set.of(
            "POST /api/auth/login",
            "POST /api/auth/google",
            "GET /api/health",
            "GET /api/health/live",
            "GET /api/public/consents/{token}",
            "POST /api/public/consents/{token}",
            "GET /api/public/invitations/{token}",
            "POST /api/public/invitations/{token}");

    private static final Set<String> EMPLOYEE = Set.of(
            "GET /api/auth/me",
            "GET /api/dashboard",
            "GET /api/members",
            "POST /api/members",
            "GET /api/members/{id}",
            "PUT /api/members/{id}",
            "POST /api/members/{id}/reactivate",
            "GET /api/members/{id}/photo",
            "PUT /api/members/{id}/photo",
            "DELETE /api/members/{id}/photo",
            "GET /api/members/{id}/photo-consents",
            "POST /api/members/{id}/photo-consents",
            "POST /api/members/{id}/consent-links",
            "GET /api/photo-notice",
            "GET /api/members/{memberId}/fees",
            "GET /api/members/{memberId}/fees/preview",
            "POST /api/members/{memberId}/fees",
            "POST /api/fees/{feeId}/payments",
            "GET /api/prices",
            "GET /api/day-passes/price",
            "POST /api/day-passes",
            "GET /api/drinks",
            "POST /api/drink-sales");

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping mappings;

    @Autowired
    private JwtTokenService tokenService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbc;

    /** Un empleado de verdad en la base, para probar con su token. */
    @BeforeEach
    void createEmployee() {
        userRepository.save(new AppUser("empleado", "hash", Role.EMPLOYEE));
    }

    @AfterEach
    void deleteEmployee() {
        jdbc.update("DELETE FROM users WHERE username = 'empleado'");
    }

    /** Todos los endpoints de la API que piden sesión: "GET /api/members/{id}". */
    private Set<String> protectedEndpoints() {
        var endpoints = new TreeSet<String>();
        mappings.getHandlerMethods().keySet().forEach(info -> info.getPatternValues().stream()
                .filter(path -> path.startsWith("/api/"))
                .forEach(path -> info.getMethodsCondition().getMethods()
                        .forEach(method -> endpoints.add(method + " " + path))));
        assertThat(endpoints).containsAll(PUBLIC).containsAll(EMPLOYEE);
        endpoints.removeAll(PUBLIC);
        return endpoints;
    }

    /** Llama con un id que no existe y sin datos: pasa la seguridad o no, pero nunca llega a cambiar nada. */
    private int statusAs(Role role, String endpoint) {
        String[] parts = endpoint.split(" ");
        String path = parts[1].replace("{type}", "DUE").replaceAll("\\{\\w+}", "999999");
        return mvc.method(HttpMethod.valueOf(parts[0])).uri(path)
                .with(user("alguien").roles(role.name()))
                .contentType(MediaType.APPLICATION_JSON)
                .exchange().getResponse().getStatus();
    }

    @Test
    void elEmpleadoSoloPuedeUsarLosEndpointsHabilitados() {
        var allowed = new TreeSet<String>();
        for (String endpoint : protectedEndpoints()) {
            if (statusAs(Role.EMPLOYEE, endpoint) != 403) {
                allowed.add(endpoint);
            }
        }

        assertThat(allowed).containsExactlyInAnyOrderElementsOf(EMPLOYEE);
    }

    @Test
    void elDuenioPuedeUsarTodo() {
        assertThat(protectedEndpoints()).allSatisfy(
                endpoint -> assertThat(statusAs(Role.ADMIN, endpoint)).isNotIn(401, 403));
    }

    @Test
    void sinSesionTodoLoProtegidoDevuelve401() {
        assertThat(protectedEndpoints()).allSatisfy(endpoint -> {
            String[] parts = endpoint.split(" ");
            assertThat(mvc.method(HttpMethod.valueOf(parts[0])).uri(parts[1].replaceAll("\\{\\w+}", "1")).exchange())
                    .hasStatus(401);
        });
    }

    // ----------------------------------------------------------------- con el token de un empleado

    private String employeeToken() {
        return tokenService.issue(UsernamePasswordAuthenticationToken.authenticated("empleado", null,
                AuthorityUtils.createAuthorityList(Role.EMPLOYEE.authority()))).value();
    }

    private int get(String path, String token) {
        return mvc.get().uri(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .exchange().getResponse().getStatus();
    }

    @Test
    void elEmpleadoVeElPanelSinRecordatorios() {
        var result = mvc.get().uri("/api/dashboard")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + employeeToken()).exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.members.upToDate").isNotNull();
        assertThat(result).bodyJson().extractingPath("$.reminders").isEqualTo(List.of());
    }

    @Test
    void elRechazoExplicaElMotivo() {
        var result = mvc.get().uri("/api/reports/cash?month=2026-12")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + employeeToken()).exchange();

        assertThat(result).hasStatus(403);
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("No tenés permiso para realizar esta acción.");
    }

    @Test
    void alQuitarleElAccesoSuSesionSeCortaEnElMomento() {
        String token = employeeToken();
        assertThat(get("/api/members", token)).isEqualTo(200);

        jdbc.update("UPDATE users SET active = FALSE WHERE username = 'empleado'");

        assertThat(get("/api/members", token)).isEqualTo(401);
    }

    @Test
    void elRolSaleDeLaBaseYNoDelToken() {
        // Un token emitido como ADMIN, de alguien que hoy es empleado.
        String oldToken = tokenService.issue(UsernamePasswordAuthenticationToken.authenticated("empleado", null,
                AuthorityUtils.createAuthorityList(Role.ADMIN.authority()))).value();

        assertThat(get("/api/members", oldToken)).isEqualTo(200);
        assertThat(get("/api/settings", oldToken)).isEqualTo(403);
    }
}
