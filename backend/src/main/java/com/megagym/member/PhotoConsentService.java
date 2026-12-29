package com.megagym.member;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;

/** Registro del consentimiento para guardar la foto (secciones 5.1 y 10 de CLAUDE.md). */
@Service
@Transactional(readOnly = true)
public class PhotoConsentService {

    static final int ADULT_AGE = 18;

    private final PhotoConsentRepository repository;
    private final MemberRepository memberRepository;
    private final MemberPhotoService photoService;
    private final Clock clock;

    public PhotoConsentService(PhotoConsentRepository repository, MemberRepository memberRepository,
            MemberPhotoService photoService, Clock clock) {
        this.repository = repository;
        this.memberRepository = memberRepository;
        this.photoService = photoService;
        this.clock = clock;
    }

    @Transactional
    public PhotoConsentResponse register(Long memberId, PhotoConsentRequest request) {
        return request.accepted() ? acceptOnPaper(memberId, request) : decline(memberId);
    }

    public List<PhotoConsentResponse> history(Long memberId) {
        findMember(memberId);
        return repository.findByMemberIdOrderByIdDesc(memberId).stream().map(PhotoConsentResponse::from).toList();
    }

    /** Aceptó desde su teléfono (ver ConsentLinkService, que ya comprobó el enlace y el DNI). */
    @Transactional
    void acceptByLink(Long memberId, String noticeText, String guardianName, String guardianDni) {
        LocalDate today = LocalDate.now(clock);
        Guardian guardian = guardian(memberId, today, guardianName, guardianDni);
        save(PhotoConsent.acceptedByLink(memberId, noticeText, today, guardian.name(), guardian.dni(), clock.instant()));
    }

    /** Dijo que no desde su teléfono. Se registra siempre: es lo que espera ver el dueño en su pantalla. */
    @Transactional
    void declineByLink(Long memberId) {
        photoService.delete(memberId);
        save(PhotoConsent.declined(memberId, LocalDate.now(clock), clock.instant()));
    }

    static boolean isMinor(Member member, Clock clock) {
        return isMinor(member, LocalDate.now(clock));
    }

    // ----------------------------------------------------------------- auxiliares

    private PhotoConsentResponse acceptOnPaper(Long memberId, PhotoConsentRequest request) {
        LocalDate signedOn = request.signedOn() != null ? request.signedOn() : LocalDate.now(clock);
        Guardian guardian = guardian(memberId, signedOn, request.guardianName(), request.guardianDni());
        return save(PhotoConsent.accepted(memberId, ConsentMethod.PAPER, signedOn, guardian.name(), guardian.dni(),
                clock.instant()));
    }

    /** También sirve para un socio dado de baja: puede pedir que se borre su foto después de irse. */
    private PhotoConsentResponse decline(Long memberId) {
        findMember(memberId);
        photoService.delete(memberId); // sin permiso, la foto no se puede conservar

        Optional<PhotoConsent> current = repository.findFirstByMemberIdOrderByIdDesc(memberId);
        if (current.isPresent() && !current.get().isAccepted()) {
            return PhotoConsentResponse.from(current.get()); // ya estaba registrado: no se repite
        }
        return save(PhotoConsent.declined(memberId, LocalDate.now(clock), clock.instant()));
    }

    private record Guardian(String name, String dni) {
    }

    /** Comprueba y normaliza los datos del adulto. Por un menor son obligatorios; si no hay, van en null. */
    private Guardian guardian(Long memberId, LocalDate decidedOn, String rawName, String rawDni) {
        Member member = memberRepository.findByIdAndActiveTrue(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un socio activo con id " + memberId + "."));
        String name = rawName == null || rawName.isBlank() ? null : MemberService.clean(rawName);
        String dni = MemberService.normalizeDni(rawDni);

        if ((name == null) != (dni == null)) {
            throw new BusinessRuleException("Del adulto responsable hacen falta el nombre y el DNI.");
        }
        if (name == null && isMinor(member, decidedOn)) {
            throw new BusinessRuleException("El socio es menor de edad: tiene que aceptar un adulto responsable.");
        }
        if (dni != null && dni.equals(member.getDni())) {
            throw new BusinessRuleException("El DNI del adulto responsable no puede ser el del socio.");
        }
        return new Guardian(name, dni);
    }

    /** La fecha de nacimiento es opcional: si falta, no se puede saber. */
    private static boolean isMinor(Member member, LocalDate on) {
        return member.getBirthDate() != null && member.getBirthDate().plusYears(ADULT_AGE).isAfter(on);
    }

    private PhotoConsentResponse save(PhotoConsent consent) {
        return PhotoConsentResponse.from(repository.save(consent));
    }

    private void findMember(Long memberId) {
        if (!memberRepository.existsById(memberId)) {
            throw new ResourceNotFoundException("No existe un socio con id " + memberId + ".");
        }
    }
}
