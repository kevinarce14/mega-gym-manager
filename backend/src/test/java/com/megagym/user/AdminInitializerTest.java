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
        return initializer(username, password, reset, "");
    }

    private AdminInitializer initializer(String username, String password, boolean reset, String email) {
        return new AdminInitializer(repository, encoder, new AdminProperties(username, password, reset, email, " César "));
    }

    private AppUser existingAdmin(String email) {
        AppUser existing = new AppUser("admin", "hash", Role.ADMIN);
        existing.changeEmail(email);
        existing.linkGoogleAccount("sub-1");
        when(repository.count()).thenReturn(1L);
        when(repository.findByUsername("admin")).thenReturn(Optional.of(existing));
        return existing;
    }

    @Test
    void creaElAdminConSuCuentaDeGoogle() {
        when(repository.count()).thenReturn(0L);

        initializer("admin", "clave-segura", false, " Duenio@Example.com ").run(null);

        var captor = ArgumentCaptor.forClass(AppUser.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("duenio@example.com");
        assertThat(captor.getValue().getName()).isEqualTo("César");
    }

    @Test
    void siElEmailNoCambioConservaLaCuentaVinculada() {
        AppUser existing = existingAdmin("duenio@example.com");

        initializer("admin", "clave-segura", false, "Duenio@example.com").run(null);

        assertThat(existing.getGoogleSub()).isEqualTo("sub-1");
        assertThat(existing.getName()).isEqualTo("César"); // el nombre sí se actualiza
    }

    @Test
    void siElEmailEsDeUnEmpleadoArrancaIgualSinCambiarlo() {
        AppUser existing = existingAdmin("viejo@example.com");
        when(repository.findByEmail("juan@example.com"))
                .thenReturn(Optional.of(AppUser.pendingEmployee("Juan", "juan@example.com", "sub-2")));

        initializer("admin", "clave-segura", false, "juan@example.com").run(null);

        assertThat(existing.getEmail()).isEqualTo("viejo@example.com");
    }

    @Test
    void alCambiarElEmailSacaLaCuentaAnterior() {
        AppUser existing = existingAdmin("viejo@example.com");

        initializer("admin", "clave-segura", false, "nuevo@example.com").run(null);

        assertThat(existing.getEmail()).isEqualTo("nuevo@example.com");
        assertThat(existing.getGoogleSub()).isNull();
        assertThat(existing.getPasswordHash()).isEqualTo("hash");
    }

    @Test
    void sinEmailElAdminDejaDeEntrarConGoogle() {
        AppUser existing = existingAdmin("viejo@example.com");

        initializer("admin", "clave-segura", false, "").run(null);

        assertThat(existing.getEmail()).isNull();
        assertThat(existing.getGoogleSub()).isNull();
    }

    @Test
    void unEmailInvalidoCortaElArranque() {
        assertThatThrownBy(() -> initializer("admin", "clave-segura", false, "no-es-un-email").run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_EMAIL");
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
    void siYaHayUsuariosNoCambiaLaContrasenia() {
        AppUser existing = new AppUser("admin", "hash-actual", Role.ADMIN);
        when(repository.count()).thenReturn(1L);
        when(repository.findByUsername("admin")).thenReturn(Optional.of(existing));

        initializer("admin", "clave-segura", false).run(null);

        verify(repository, never()).save(any());
        assertThat(existing.getPasswordHash()).isEqualTo("hash-actual");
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
