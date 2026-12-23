package com.megagym.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.megagym.security.SecurityConfig;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private AuthService authService;

    private MvcTestResult login(String body) {
        return mvc.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    @Test
    void loginCorrectoDevuelveElToken() {
        when(authService.login(any())).thenReturn(
                new LoginResponse("token.jwt.firmado", "Bearer", Instant.parse("2026-12-24T09:00:00Z"), "admin"));

        var result = login("""
                { "username": "admin", "password": "clave-segura" }
                """);

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.accessToken").isEqualTo("token.jwt.firmado");
        assertThat(result).bodyJson().extractingPath("$.tokenType").isEqualTo("Bearer");
        assertThat(result).bodyJson().extractingPath("$.expiresAt").isEqualTo("2026-12-24T09:00:00Z");
    }

    @Test
    void credencialesIncorrectasDevuelven401() {
        when(authService.login(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        var result = login("""
                { "username": "admin", "password": "otra" }
                """);

        assertThat(result).hasStatus(401);
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Usuario o contraseña incorrectos.");
    }

    @Test
    void unUsuarioDeshabilitadoRecibeElMismoMensaje() {
        when(authService.login(any())).thenThrow(new DisabledException("User is disabled"));

        var result = login("""
                { "username": "admin", "password": "clave-segura" }
                """);

        assertThat(result).hasStatus(401);
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("Usuario o contraseña incorrectos.");
    }

    @Test
    void sinUsuarioNiContraseniaDevuelve400() {
        var result = login("{}");

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors.username").isEqualTo("El usuario es obligatorio");
        assertThat(result).bodyJson().extractingPath("$.errors.password").isEqualTo("La contraseña es obligatoria");
        verifyNoInteractions(authService);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void meDevuelveElUsuarioDeLaSesion() {
        var result = mvc.get().uri("/api/auth/me").exchange();

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.username").isEqualTo("admin");
        assertThat(result).bodyJson().extractingPath("$.roles[0]").isEqualTo("ADMIN");
    }

    @Test
    void meSinSesionDevuelve401() {
        assertThat(mvc.get().uri("/api/auth/me").exchange()).hasStatus(401);
    }
}
