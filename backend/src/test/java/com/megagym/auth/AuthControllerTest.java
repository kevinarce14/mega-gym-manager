package com.megagym.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.security.SecurityConfig;
import com.megagym.user.Role;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvcTester mvc;

    /** Lo pide SecurityConfig para revisar que el usuario del token siga activo. */
    @MockitoBean
    private UserDetailsService userDetailsService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private GoogleLoginService googleLoginService;

    private MvcTestResult login(String body) {
        return mvc.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    private MvcTestResult loginWithGoogle(String body) {
        return mvc.post().uri("/api/auth/google").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    @Test
    void sinCredencialDeGoogleDevuelve400() {
        var result = loginWithGoogle("{}");

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors.credential").isEqualTo("Falta la credencial de Google");
        verifyNoInteractions(googleLoginService);
    }

    @Test
    void unaCredencialDeGoogleInvalidaDevuelve401SinElMotivo() {
        when(googleLoginService.login(any())).thenThrow(new InvalidGoogleTokenException("firma incorrecta"));

        var result = loginWithGoogle("{ \"credential\": \"x\" }");

        assertThat(result).hasStatus(401);
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("No pudimos verificar tu cuenta de Google. Probá de nuevo.");
    }

    @Test
    void siGoogleNoRespondeDevuelve503() {
        when(googleLoginService.login(any())).thenThrow(new GoogleLoginUnavailableException("No responde."));

        assertThat(loginWithGoogle("{ \"credential\": \"x\" }")).hasStatus(503);
    }

    @Test
    void loginCorrectoDevuelveElToken() {
        when(authService.login(any())).thenReturn(
                new LoginResponse("token.jwt.firmado", "Bearer", Instant.parse("2026-12-24T09:00:00Z"), "admin",
                        "César", Role.ADMIN));

        var result = login("""
                { "username": "admin", "password": "clave-segura" }
                """);

        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.accessToken").isEqualTo("token.jwt.firmado");
        assertThat(result).bodyJson().extractingPath("$.role").isEqualTo("ADMIN");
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

    @Test
    void usuarioBloqueadoDevuelve429ConRetryAfter() {
        when(authService.login(any())).thenThrow(new TooManyLoginAttemptsException(Duration.ofMinutes(15)));

        var result = login("""
                { "username": "admin", "password": "clave-segura" }
                """);

        assertThat(result).hasStatus(429).hasHeader(HttpHeaders.RETRY_AFTER, "900");
        assertThat(result).bodyJson().extractingPath("$.detail")
                .isEqualTo("Demasiados intentos fallidos. Probá de nuevo en 15 minutos.");
    }

    // ---------------------------------------------------------------- cambio de contraseña

    private MvcTestResult changePassword(String body) {
        return mvc.put().uri("/api/auth/password").contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void cambiarLaContraseniaDevuelve204() {
        var result = changePassword("""
                { "currentPassword": "clave-vieja", "newPassword": "clave-nueva" }
                """);

        assertThat(result).hasStatus(204);
        verify(authService).changePassword(eq("admin"), any());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void laContraseniaActualIncorrectaDevuelve400() {
        doThrow(new BusinessRuleException("La contraseña actual no es correcta."))
                .when(authService).changePassword(eq("admin"), any());

        var result = changePassword("""
                { "currentPassword": "otra", "newPassword": "clave-nueva" }
                """);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("La contraseña actual no es correcta.");
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void unaContraseniaNuevaCortaDevuelve400() {
        var result = changePassword("""
                { "currentPassword": "clave-vieja", "newPassword": "corta" }
                """);

        assertThat(result).hasStatus(400);
        assertThat(result).bodyJson().extractingPath("$.errors.newPassword")
                .isEqualTo("La contraseña nueva tiene que tener entre 8 y 72 caracteres");
        verifyNoInteractions(authService);
    }

    @Test
    void cambiarLaContraseniaSinSesionDevuelve401() {
        assertThat(changePassword("""
                { "currentPassword": "clave-vieja", "newPassword": "clave-nueva" }
                """)).hasStatus(401);
    }
}
