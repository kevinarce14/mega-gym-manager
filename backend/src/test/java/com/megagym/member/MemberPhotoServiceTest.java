package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class MemberPhotoServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-26T15:00:00Z");
    private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3 };

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private MemberPhotoRepository photoRepository;

    @Mock
    private PhotoConsentRepository consentRepository;

    private MemberPhotoService service;
    private Member member;

    @BeforeEach
    void setUp() {
        service = new MemberPhotoService(memberRepository, photoRepository, consentRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
        member = new Member("Ana", "Gómez", "5491130601712", LocalDate.of(2026, 1, 10));
    }

    private void memberIsActive() {
        when(memberRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(member));
        lastDecisionIs(PhotoConsent.accepted(1L, ConsentMethod.PAPER, LocalDate.of(2026, 1, 10), null, null, NOW));
    }

    private void lastDecisionIs(PhotoConsent consent) {
        when(consentRepository.findFirstByMemberIdOrderByIdDesc(1L)).thenReturn(Optional.ofNullable(consent));
    }

    @Test
    void guardaLaFotoConSusDatos() {
        memberIsActive();

        service.save(1L, JPEG);

        var saved = ArgumentCaptor.forClass(MemberPhoto.class);
        verify(photoRepository).save(saved.capture());
        assertThat(saved.getValue().getMemberId()).isEqualTo(1L);
        assertThat(saved.getValue().getContent()).isEqualTo(JPEG);
        assertThat(saved.getValue().getContentType()).isEqualTo("image/jpeg");
        assertThat(saved.getValue().getSizeBytes()).isEqualTo(JPEG.length);
        assertThat(saved.getValue().getUpdatedAt()).isEqualTo(NOW);
        assertThat(member.isHasPhoto()).isTrue();
    }

    @Test
    void sinConsentimientoNoSeGuarda() {
        memberIsActive();

        for (PhotoConsent decision : new PhotoConsent[] {null, PhotoConsent.declined(1L, LocalDate.of(2026, 1, 10), NOW)}) {
            lastDecisionIs(decision);
            assertRejected(JPEG, "Para guardar la foto, el socio tiene que haber aceptado.");
        }
    }

    @Test
    void aceptaHasta300KB() {
        memberIsActive();

        service.save(1L, Arrays.copyOf(JPEG, MemberPhotoService.MAX_SIZE_BYTES));

        assertThat(member.isHasPhoto()).isTrue();
    }

    @Test
    void rechazaMasDe300KB() {
        memberIsActive();

        assertRejected(Arrays.copyOf(JPEG, MemberPhotoService.MAX_SIZE_BYTES + 1),
                "La foto es demasiado pesada: puede tener hasta 300 KB.");
    }

    @Test
    void rechazaArchivosQueNoSonImagenes() {
        memberIsActive();

        assertRejected("hola".getBytes(), "La foto tiene que ser una imagen JPEG, PNG o WebP.");
    }

    private void assertRejected(byte[] content, String message) {
        assertThatThrownBy(() -> service.save(1L, content))
                .isInstanceOf(BusinessRuleException.class).hasMessage(message);
        verifyNoInteractions(photoRepository);
        assertThat(member.isHasPhoto()).isFalse();
    }

    @Test
    void sePuedeBorrarLaFotoDeUnSocioDadoDeBaja() {
        member.setHasPhoto(true);
        member.deactivate();
        when(memberRepository.findById(1L)).thenReturn(Optional.of(member));

        service.delete(1L);

        verify(photoRepository).deleteById(1L);
        assertThat(member.isHasPhoto()).isFalse();
    }

    @Test
    void pedirUnaFotoQueNoExisteDaError() {
        assertThatThrownBy(() -> service.get(1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.getUpdatedAt(1L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
