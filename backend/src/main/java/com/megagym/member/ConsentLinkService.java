package com.megagym.member;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.SecretToken;
import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.settings.SettingsService;

/** Consentimiento desde el teléfono del socio: el dueño muestra un QR y el socio lee el aviso y responde. */
@Service
@Transactional(readOnly = true)
public class ConsentLinkService {

    static final Duration DURATION = Duration.ofMinutes(15);

    private final ConsentLinkRepository repository;
    private final MemberRepository memberRepository;
    private final PhotoConsentService consentService;
    private final PhotoNotice notice;
    private final SettingsService settingsService;
    private final Clock clock;

    public ConsentLinkService(ConsentLinkRepository repository, MemberRepository memberRepository,
            PhotoConsentService consentService, PhotoNotice notice, SettingsService settingsService, Clock clock) {
        this.repository = repository;
        this.memberRepository = memberRepository;
        this.consentService = consentService;
        this.notice = notice;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    /** Lo pide el dueño. El enlace anterior del socio, si había, deja de servir. */
    @Transactional
    public ConsentLinkResponse create(Long memberId, boolean markedAsMinor) {
        Member member = memberRepository.findByIdAndActiveTrue(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un socio activo con id " + memberId + "."));
        boolean minor = markedAsMinor || PhotoConsentService.isMinor(member, clock);
        if (!minor && member.getDni() == null) {
            throw new BusinessRuleException("Cargá el DNI del socio: lo va a necesitar para confirmar que es él.");
        }
        notice.text(); // si faltan los datos del responsable, avisa ahora y no cuando el socio abre el enlace

        repository.deleteByMemberId(memberId);
        String token = SecretToken.generate();
        Instant expiresAt = clock.instant().plus(DURATION);
        repository.save(new ConsentLink(memberId, SecretToken.hash(token), minor, expiresAt));
        return new ConsentLinkResponse(token, minor, expiresAt);
    }

    /** Sin login: lo que ve quien abre el enlace. */
    public ConsentPage open(String token) {
        ConsentLink link = usable(token, repository::findByTokenHash);
        return new ConsentPage(findMember(link).getFirstName(), link.isMinor(), settingsService.current().getGymName(),
                PhotoConsent.NOTICE_VERSION, notice.text(), link.getExpiresAt());
    }

    /**
     * Sin login: guarda la respuesta y el enlace deja de servir.
     *
     * noRollbackFor: una excepción deshace la transacción, y con ella se perdería el conteo de DNI
     * equivocados. Para ese caso se pide guardar igual.
     */
    @Transactional(noRollbackFor = WrongDniException.class)
    public void answer(String token, ConsentAnswer answer) {
        ConsentLink link = usable(token, repository::findByTokenHashForUpdate);
        if (!answer.accepted()) {
            link.markUsed(clock.instant());
            consentService.declineByLink(link.getMemberId());
            return;
        }
        if (answer.noticeVersion() != PhotoConsent.NOTICE_VERSION) {
            throw new BusinessRuleException("El aviso cambió. Volvé a abrir el enlace para leer el nuevo.");
        }
        String dni = MemberService.normalizeDni(answer.dni());
        if (dni == null) {
            throw new BusinessRuleException("Escribí tu DNI para confirmar.");
        }
        if (!link.isMinor() && !dni.equals(findMember(link).getDni())) {
            link.registerWrongDni();
            throw new WrongDniException();
        }
        link.markUsed(clock.instant());
        consentService.acceptByLink(link.getMemberId(), notice.text(),
                link.isMinor() ? answer.guardianName() : null, link.isMinor() ? dni : null);
    }

    // ----------------------------------------------------------------- auxiliares

    private interface Finder {
        Optional<ConsentLink> find(String tokenHash);
    }

    /** Vencido, usado o inventado: el mismo mensaje, para no dar pistas a quien prueba códigos. */
    private ConsentLink usable(String token, Finder finder) {
        return Optional.of(token)
                .filter(SecretToken::isWellFormed)
                .flatMap(valid -> finder.find(SecretToken.hash(valid)))
                .filter(link -> link.isUsable(clock.instant()))
                .orElseThrow(ConsentLinkService::notUsable);
    }

    private Member findMember(ConsentLink link) {
        return memberRepository.findByIdAndActiveTrue(link.getMemberId()).orElseThrow(ConsentLinkService::notUsable);
    }

    private static ResourceNotFoundException notUsable() {
        return new ResourceNotFoundException("Este código venció o ya se usó. Pedí otro en el mostrador.");
    }
}
