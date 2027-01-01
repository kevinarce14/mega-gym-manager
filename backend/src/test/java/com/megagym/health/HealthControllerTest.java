package com.megagym.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.megagym.security.SecurityConfig;
import com.megagym.health.HealthResponse.Status;

/**
 * Test de la capa web: levanta solo el controller (sin base de datos) y reemplaza
 * el service por un mock para controlar qué devuelve.
 */
@WebMvcTest(HealthController.class)
@Import(SecurityConfig.class) // @WebMvcTest no carga las @Configuration: sin esto aplica la seguridad por defecto de Spring Boot
class HealthControllerTest {

    @Autowired
    private MockMvcTester mvc;

    /** Lo pide SecurityConfig para revisar que el usuario del token siga activo. */
    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private HealthService healthService;

    @Test
    void devuelve200CuandoLaBaseResponde() {
        when(healthService.check()).thenReturn(
                new HealthResponse(Status.UP, "PostgreSQL 17", "1", OffsetDateTime.now()));

        assertThat(mvc.get().uri("/api/health"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.status").isEqualTo("UP");
    }

    @Test
    void liveEsPublicoYNoConsultaLaBase() {
        assertThat(mvc.get().uri("/api/health/live")).hasStatus(204);
        verifyNoInteractions(healthService);
    }

    @Test
    void devuelve503CuandoLaBaseNoResponde() {
        when(healthService.check()).thenReturn(
                new HealthResponse(Status.DOWN, "Sin conexión con la base de datos", null, OffsetDateTime.now()));

        assertThat(mvc.get().uri("/api/health"))
                .hasStatus(503)
                .bodyJson()
                .extractingPath("$.status").isEqualTo("DOWN");
    }
}
