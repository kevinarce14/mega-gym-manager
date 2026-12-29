package com.megagym.member;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;

/** Fotos de los socios (secciones 5.1 y 10 de CLAUDE.md). */
@Service
@Transactional(readOnly = true)
public class MemberPhotoService {

    /** El frontend las manda de unos 50 KB: esto es un tope de seguridad. */
    static final int MAX_SIZE_BYTES = 300 * 1024;

    private final MemberRepository memberRepository;
    private final MemberPhotoRepository photoRepository;
    private final PhotoConsentRepository consentRepository;
    private final Clock clock;

    public MemberPhotoService(MemberRepository memberRepository, MemberPhotoRepository photoRepository,
            PhotoConsentRepository consentRepository, Clock clock) {
        this.memberRepository = memberRepository;
        this.photoRepository = photoRepository;
        this.consentRepository = consentRepository;
        this.clock = clock;
    }

    /** Guarda la foto del socio. Si ya tenía una, la reemplaza. */
    @Transactional
    public void save(Long memberId, byte[] content) {
        Member member = memberRepository.findByIdAndActiveTrue(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un socio activo con id " + memberId + "."));
        boolean accepted = consentRepository.findFirstByMemberIdOrderByIdDesc(memberId)
                .map(PhotoConsent::isAccepted).orElse(false);
        if (!accepted) {
            throw new BusinessRuleException("Para guardar la foto, el socio tiene que haber aceptado.");
        }
        if (content.length > MAX_SIZE_BYTES) {
            throw new BusinessRuleException("La foto es demasiado pesada: puede tener hasta 300 KB.");
        }
        PhotoFormat format = PhotoFormat.detect(content)
                .orElseThrow(() -> new BusinessRuleException("La foto tiene que ser una imagen JPEG, PNG o WebP."));

        photoRepository.save(new MemberPhoto(memberId, content, format, Instant.now(clock)));
        member.setHasPhoto(true);
    }

    public MemberPhoto get(Long memberId) {
        return photoRepository.findById(memberId).orElseThrow(() -> noPhoto(memberId));
    }

    /** Cuándo se cargó la foto. Cambia cada vez que se reemplaza, así que identifica su versión. */
    public Instant getUpdatedAt(Long memberId) {
        return photoRepository.findUpdatedAt(memberId).orElseThrow(() -> noPhoto(memberId));
    }

    /**
     * Borra la foto. También funciona con socios dados de baja, que pueden pedirlo después de irse.
     * Si no había foto no hace nada (operación idempotente).
     */
    @Transactional
    public void delete(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un socio con id " + memberId + "."));
        photoRepository.deleteById(memberId);
        member.setHasPhoto(false);
    }

    private static ResourceNotFoundException noPhoto(Long memberId) {
        return new ResourceNotFoundException("El socio con id " + memberId + " no tiene foto.");
    }
}
