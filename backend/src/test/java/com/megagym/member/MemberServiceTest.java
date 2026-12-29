package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.DuplicateResourceException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.fee.MemberBillingService;

/**
 * Test unitario del service: sin Spring y sin base de datos.
 * El repositorio es un mock de Mockito y el reloj está fijo en el 20/12/2026.
 */
@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 20);

    @Mock
    private MemberRepository repository;

    @Mock
    private MemberDeactivationRepository deactivationRepository;

    @Mock
    private PhotoConsentRepository consentRepository;

    @Mock
    private MemberBillingService billingService;

    private MemberService service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(ZonedDateTime.of(TODAY.atTime(10, 0), ZONE).toInstant(), ZONE);
        // Inyección por constructor "a mano": así de simple es testear sin Spring.
        service = new MemberService(repository, deactivationRepository, consentRepository, billingService, fixedClock);
    }

    private static MemberRequest request(String phone, String dni) {
        return new MemberRequest("  Juan  Carlos ", " Pérez ", phone, dni, null, null, null, null);
    }

    private static Member existingMember() {
        Member member = new Member("Ana", "Gómez", "5491130601712", LocalDate.of(2026, 1, 10));
        member.setDni("30111222");
        return member;
    }

    @Nested
    class Create {

        @BeforeEach
        void saveReturnsArgument() {
            // save() devuelve el mismo objeto que recibe (como haría JPA, pero sin id)
            when(repository.save(any(Member.class))).thenAnswer(invocation -> invocation.getArgument(0));
        }

        @Test
        void creaSocioConLosDatosMinimos() {
            MemberResponse response = service.create(request("11 15 3060-1712", null));

            assertThat(response.firstName()).isEqualTo("Juan Carlos");
            assertThat(response.lastName()).isEqualTo("Pérez");
            assertThat(response.phone()).isEqualTo("5491130601712");
            assertThat(response.dni()).isNull();
            assertThat(response.incomplete()).isTrue();
            assertThat(response.active()).isTrue();
        }

        @Test
        void usaLaFechaDeHoySiNoSeIndicaFechaDeAlta() {
            MemberResponse response = service.create(request("11 3060-1712", null));

            assertThat(response.joinedAt()).isEqualTo(TODAY);
        }

        @Test
        void respetaLaFechaDeAltaIndicada() {
            LocalDate joinedAt = LocalDate.of(2026, 11, 1);
            MemberRequest request = new MemberRequest("Juan", "Pérez", "11 3060-1712", null, null, null, null, joinedAt);

            assertThat(service.create(request).joinedAt()).isEqualTo(joinedAt);
        }

        @Test
        void normalizaDniConPuntosYCamposOpcionales() {
            MemberRequest request = new MemberRequest("Juan", "Pérez", "11 3060-1712", "30.111.222",
                    LocalDate.of(1990, 5, 3), "  Juan@Mail.COM ", "   ", null);

            MemberResponse response = service.create(request);

            assertThat(response.dni()).isEqualTo("30111222");
            assertThat(response.incomplete()).isFalse();
            assertThat(response.email()).isEqualTo("juan@mail.com");
            assertThat(response.notes()).isNull();
            assertThat(response.photoConsent()).isNull(); // todavía no se le preguntó
        }
    }

    @Test
    void createRechazaDniDuplicado() {
        when(repository.findByDni("30111222")).thenReturn(Optional.of(existingMember()));

        assertThatThrownBy(() -> service.create(request("11 3060-1712", "30111222")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Ya existe un socio con el DNI 30111222.");
        verify(repository, never()).save(any());
    }

    @Test
    void createRechazaDniInvalido() {
        assertThatThrownBy(() -> service.create(request("11 3060-1712", "30A11222")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("7 u 8 números");
    }

    @Test
    void createRechazaTelefonoInvalido() {
        assertThatThrownBy(() -> service.create(request("123", null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void getFallaSiElSocioNoExisteOEstaDadoDeBaja() {
        when(repository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("No existe un socio activo con id 99.");
    }

    @Test
    void updateModificaLosDatosSinLlamarASave() {
        Member member = existingMember();
        when(repository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(member));

        MemberResponse response = service.update(1L, request("0221 15 456-7890", "30111222"));

        assertThat(response.firstName()).isEqualTo("Juan Carlos");
        assertThat(response.phone()).isEqualTo("5492214567890");
        assertThat(response.joinedAt()).isEqualTo(LocalDate.of(2026, 1, 10)); // no se pisa si no viene
        verify(repository, never()).save(any()); // el UPDATE lo hace JPA al cerrar la transacción
    }

    @Test
    void updateRechazaDniDeOtroSocio() {
        when(repository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(existingMember()));
        when(repository.findByDniAndIdNot("40555666", 1L)).thenReturn(Optional.of(existingMember()));

        assertThatThrownBy(() -> service.update(1L, request("11 3060-1712", "40555666")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateNoPermiteBorrarElDni() {
        Member member = existingMember();
        when(repository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> service.update(1L, request("11 3060-1712", "")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("no borrar");
        assertThat(member.getDni()).isEqualTo("30111222");
    }

    @Test
    void updateDeUnSocioViejoSinDniNoLoExige() {
        Member member = existingMember();
        member.setDni(null);
        when(repository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(member));

        assertThat(service.update(1L, request("11 3060-1712", "")).incomplete()).isTrue();
        assertThat(service.update(1L, request("11 3060-1712", "30111222")).incomplete()).isFalse();
    }

    @Test
    void createConDniDeUnSocioDadoDeBajaAvisaQueSePuedeReactivar() {
        Member inactive = existingMember();
        inactive.deactivate();
        when(repository.findByDni("30111222")).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.create(request("11 3060-1712", "30.111.222")))
                .isInstanceOf(InactiveMemberException.class)
                .hasMessage("Ana Gómez ya fue socio con el DNI 30111222 y está dado de baja.");
        verify(repository, never()).save(any());
    }

    @Test
    void reactivateVuelveAActivarAlSocioConSusDatos() {
        Member member = existingMember();
        member.deactivate();
        MemberDeactivation deactivation = new MemberDeactivation(member, TODAY.minusMonths(2));
        when(repository.findById(1L)).thenReturn(Optional.of(member));
        when(deactivationRepository.findByMemberIdAndReactivatedOnIsNull(1L)).thenReturn(Optional.of(deactivation));

        MemberResponse response = service.reactivate(1L);

        assertThat(deactivation.getReactivatedOn()).isEqualTo(TODAY);

        assertThat(response.active()).isTrue();
        assertThat(response.dni()).isEqualTo("30111222");
        assertThat(response.joinedAt()).isEqualTo(LocalDate.of(2026, 1, 10));
    }

    @Test
    void reactivateFallaSiElSocioNoExiste() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reactivate(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deactivateHaceBajaLogica() {
        Member member = existingMember();
        when(repository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(member));

        service.deactivate(1L);

        assertThat(member.isActive()).isFalse();
        verify(deactivationRepository).save(argThat(saved -> saved.getMember() == member && TODAY.equals(saved.getDeactivatedOn())));
        verify(repository, never()).delete(any(Member.class)); // nunca se borra la fila
    }
}
