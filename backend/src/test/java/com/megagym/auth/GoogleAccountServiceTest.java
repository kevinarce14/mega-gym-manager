package com.megagym.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.megagym.user.AppUser;
import com.megagym.user.Role;
import com.megagym.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class GoogleAccountServiceTest {

    private static final String EMAIL = "duenio@example.com";

    @Mock
    private UserRepository repository;

    @InjectMocks
    private GoogleAccountService service;

    private final AppUser user = new AppUser("admin", "hash", Role.ADMIN);

    @BeforeEach
    void setUp() {
        user.changeEmail(EMAIL);
        lenient().when(repository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    private void assertNotAllowed(GoogleAccount account) {
        assertThatThrownBy(() -> service.findAllowedUser(account))
                .isInstanceOf(GoogleAccountNotAllowedException.class)
                .hasMessage("Tu cuenta de Google no está habilitada en MEGA GYM.");
    }

    @Test
    void laPrimeraVezReconocePorEmailYGuardaElIdDeLaCuenta() {
        assertThat(service.findAllowedUser(new GoogleAccount("sub-1", EMAIL))).isSameAs(user);
        assertThat(user.getGoogleSub()).isEqualTo("sub-1");
    }

    @Test
    void despuesReconocePorElIdAunqueCambieElEmail() {
        user.linkGoogleAccount("sub-1");
        lenient().when(repository.findByGoogleSub("sub-1")).thenReturn(Optional.of(user));

        assertThat(service.findAllowedUser(new GoogleAccount("sub-1", "nuevo@example.com"))).isSameAs(user);
    }

    @Test
    void otraCuentaConElMismoEmailNoEntra() {
        user.linkGoogleAccount("sub-1");

        assertNotAllowed(new GoogleAccount("sub-2", EMAIL));
        assertThat(user.getGoogleSub()).isEqualTo("sub-1");
    }

    @Test
    void unaCuentaNoRegistradaNoEntra() {
        assertNotAllowed(new GoogleAccount("sub-9", "nadie@example.com"));
    }

    @Test
    void unUsuarioInactivoNoEntraNiVinculaSuCuenta() {
        ReflectionTestUtils.setField(user, "active", false);

        assertNotAllowed(new GoogleAccount("sub-1", EMAIL));
        assertThat(user.getGoogleSub()).isNull();
    }
}
