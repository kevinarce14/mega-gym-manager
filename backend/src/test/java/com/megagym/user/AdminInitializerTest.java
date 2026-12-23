package com.megagym.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Test unitario de AdminInitializer: repositorio simulado y BCrypt real (con pocas rondas, para que sea rápido). */
@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    @Mock
    private UserRepository repository;

    private AdminInitializer initializer(String username, String password, boolean reset) {
        return new AdminInitializer(repository, encoder, new AdminProperties(username, password, reset));
    }

    @Test
    void conLaTablaVaciaCreaElAdminConLaContraseniaHasheada() {
        when(repository.count()).thenReturn(0L);

        initializer("  Dueño ", "clave-segura", false).run(null);

        var captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(captor.capture());
        AppUser saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("dueño");
        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
        assertThat(saved.isActive()).isTrue();
        assertThat(saved.getPasswordHash()).isNotEqualTo("clave-segura").startsWith("$2a$");
        assertThat(encoder.matches("clave-segura", saved.getPasswordHash())).isTrue();
    }

    @Test
    void siYaHayUsuariosNoCambiaNada() {
        when(repository.count()).thenReturn(1L);

        initializer("admin", "clave-segura", false).run(null);

        verify(repository, never()).save(any());
        verify(repository, never()).findByUsername(any());
    }

    @Test
    void conResetPisaLaContraseniaDelAdmin() {
        AppUser existing = new AppUser("admin", encoder.encode("clave-vieja"), Role.ADMIN);
        when(repository.count()).thenReturn(1L);
        when(repository.findByUsername("admin")).thenReturn(Optional.of(existing));

        initializer("Admin", "clave-nueva", true).run(null);

        assertThat(encoder.matches("clave-nueva", existing.getPasswordHash())).isTrue();
        verify(repository, never()).save(any());
    }

    @Test
    void conResetYUnUsuarioInexistenteNoCreaNada() {
        when(repository.count()).thenReturn(1L);
        when(repository.findByUsername("otro")).thenReturn(Optional.empty());

        initializer("otro", "clave-nueva", true).run(null);

        verify(repository, never()).save(any());
    }

    @Test
    void sinVariablesConfiguradasNoCreaNada() {
        when(repository.count()).thenReturn(0L);

        initializer("", "", false).run(null);
        initializer(null, null, false).run(null);

        verify(repository, never()).save(any());
    }

    @Test
    void unaContraseniaCortaCortaElArranque() {
        assertThatThrownBy(() -> initializer("admin", "1234567", false).run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("entre 8 y 72");
        verify(repository, never()).save(any());
    }

    @Test
    void unaContraseniaDeMasDe72CaracteresCortaElArranque() {
        assertThatThrownBy(() -> initializer("admin", "x".repeat(73), false).run(null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void unUsuarioDeMasDe50CaracteresCortaElArranque() {
        assertThatThrownBy(() -> initializer("x".repeat(51), "clave-segura", false).run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_USERNAME");
    }
}
