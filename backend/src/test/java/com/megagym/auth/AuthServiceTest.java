package com.megagym.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.security.JwtTokenService;
import com.megagym.security.JwtTokenService.IssuedToken;
import com.megagym.user.AppUser;
import com.megagym.user.Role;
import com.megagym.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenService tokenService;

    @Mock
    private LoginAttemptService loginAttempts;

    @Mock
    private UserRepository userRepository;

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(authenticationManager, tokenService, loginAttempts, userRepository, encoder);
    }

    // ------------------------------------------------------------------------------ login

    @Test
    void loginCorrectoEmiteElTokenYReiniciaLosIntentos() {
        var authenticated = UsernamePasswordAuthenticationToken.authenticated("admin", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        when(authenticationManager.authenticate(any())).thenReturn(authenticated);
        AppUser cesar = new AppUser("admin", "hash", Role.ADMIN);
        cesar.rename("César");
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(cesar));
        when(tokenService.issue(authenticated)).thenReturn(new IssuedToken("jwt", Instant.EPOCH));

        var response = service.login(new LoginRequest(" Admin ", "clave-segura"));

        assertThat(response.accessToken()).isEqualTo("jwt");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.role()).isEqualTo(Role.ADMIN);
        assertThat(response.name()).isEqualTo("César");
        verify(loginAttempts).checkNotBlocked("admin"); // el usuario se normaliza antes de contar
        verify(loginAttempts).loginSucceeded("admin");
    }

    @Test
    void loginFallidoCuentaElIntentoYPropagaElError() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> service.login(new LoginRequest("admin", "otra")))
                .isInstanceOf(BadCredentialsException.class);
        verify(loginAttempts).loginFailed("admin");
        verify(loginAttempts, never()).loginSucceeded(any());
    }

    @Test
    void unUsuarioBloqueadoNiSiquieraVerificaLaContrasenia() {
        doThrow(new TooManyLoginAttemptsException(Duration.ofMinutes(10))).when(loginAttempts).checkNotBlocked("admin");

        assertThatThrownBy(() -> service.login(new LoginRequest("admin", "clave-segura")))
                .isInstanceOf(TooManyLoginAttemptsException.class);
        verify(authenticationManager, never()).authenticate(any());
    }

    // ---------------------------------------------------------------- cambio de contraseña

    private AppUser adminWithPassword(String password) {
        AppUser user = new AppUser("admin", encoder.encode(password), Role.ADMIN);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void cambiaLaContrasenia() {
        AppUser user = adminWithPassword("clave-vieja");

        service.changePassword("admin", new ChangePasswordRequest("clave-vieja", "clave-nueva"));

        assertThat(encoder.matches("clave-nueva", user.getPasswordHash())).isTrue();
        assertThat(encoder.matches("clave-vieja", user.getPasswordHash())).isFalse();
    }

    @Test
    void conLaContraseniaActualIncorrectaNoCambiaNada() {
        AppUser user = adminWithPassword("clave-vieja");
        String hashBefore = user.getPasswordHash();

        assertThatThrownBy(() -> service.changePassword("admin", new ChangePasswordRequest("otra", "clave-nueva")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La contraseña actual no es correcta.");
        assertThat(user.getPasswordHash()).isEqualTo(hashBefore);
    }

    @Test
    void laContraseniaNuevaTieneQueSerDistinta() {
        adminWithPassword("clave-vieja");

        assertThatThrownBy(() -> service.changePassword("admin",
                new ChangePasswordRequest("clave-vieja", "clave-vieja")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("distinta");
    }
}
