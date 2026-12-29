package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class PhotoConsentServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    // 22:30 en Argentina ya es el día siguiente en UTC: la fecha tiene que ser la de acá.
    private static final ZonedDateTime NOW = ZonedDateTime.of(2026, 12, 29, 22, 30, 0, 0, ZONE);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    @Mock
    private PhotoConsentRepository repository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MemberPhotoService photoService;

    private PhotoConsentService service;
    private Member member;

    @BeforeEach
    void setUp() {
        service = new PhotoConsentService(repository, memberRepository, photoService,
                Clock.fixed(NOW.toInstant(), ZONE));
        member = new Member("Ana", "Gómez", "5491130601712", TODAY);
        member.setDni("30111222");
        lenient().when(memberRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(member));
        lenient().when(memberRepository.existsById(1L)).thenReturn(true);
        lenient().when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private PhotoConsentResponse accept(LocalDate signedOn, String guardianName, String guardianDni) {
        return service.register(1L, new PhotoConsentRequest(true, signedOn, guardianName, guardianDni));
    }

    private PhotoConsentResponse decline() {
        return service.register(1L, new PhotoConsentRequest(false, null, null, null));
    }

    @Test
    void aceptarGuardaFechaMedioYVersionDelAviso() {
        PhotoConsentResponse consent = accept(null, " ", "");

        assertThat(consent).isEqualTo(new PhotoConsentResponse(true, TODAY, ConsentMethod.PAPER,
                PhotoConsent.NOTICE_VERSION, null, null, NOW.toInstant()));
        assertThat(accept(TODAY.minusDays(3), null, null).decidedOn()).isEqualTo(TODAY.minusDays(3));
        verify(photoService, never()).delete(any());
    }

    @ParameterizedTest
    @CsvSource({ "2008-12-30, true", "2008-12-29, false" }) // cumple 18 mañana / los cumple hoy
    void porUnMenorTieneQueAceptarUnAdulto(LocalDate birthDate, boolean isMinor) {
        member.setBirthDate(birthDate);

        if (isMinor) {
            assertThatThrownBy(() -> accept(null, null, null))
                    .isInstanceOf(BusinessRuleException.class).hasMessageContaining("menor de edad");
        } else {
            assertThat(accept(null, null, null).accepted()).isTrue();
        }
        PhotoConsentResponse consent = accept(null, "Rosa  Gómez ", "20.111.222");
        assertThat(consent.guardianName()).isEqualTo("Rosa Gómez");
        assertThat(consent.guardianDni()).isEqualTo("20111222");
    }

    @ParameterizedTest
    @CsvSource({ "Rosa Gómez,", ",20111222", "Rosa Gómez,30111222", "Rosa Gómez,123" })
    void rechazaDatosDelAdultoIncompletosODelPropioSocio(String name, String dni) {
        assertThatThrownBy(() -> accept(null, name, dni)).isInstanceOf(BusinessRuleException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void noQuererFotoBorraLaQueTeniaYNoSeRepite() {
        when(repository.findFirstByMemberIdOrderByIdDesc(1L)).thenReturn(Optional.of(
                PhotoConsent.accepted(1L, ConsentMethod.PAPER, TODAY.minusMonths(1), null, null, NOW.toInstant())));

        PhotoConsentResponse declined = decline();

        verify(photoService).delete(1L);
        assertThat(declined).isEqualTo(
                new PhotoConsentResponse(false, TODAY, null, null, null, null, NOW.toInstant()));

        when(repository.findFirstByMemberIdOrderByIdDesc(1L))
                .thenReturn(Optional.of(PhotoConsent.declined(1L, TODAY.minusDays(1), NOW.toInstant())));
        assertThat(decline().decidedOn()).isEqualTo(TODAY.minusDays(1));
        verify(repository).save(any()); // una sola vez
    }

    @Test
    void unSocioDadoDeBajaPuedeRetirarSuPermisoPeroNoAceptar() {
        when(memberRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.empty());

        assertThat(decline().accepted()).isFalse();
        assertThatThrownBy(() -> accept(null, null, null)).isInstanceOf(ResourceNotFoundException.class);
    }
}
