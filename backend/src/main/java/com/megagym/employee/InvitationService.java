package com.megagym.employee;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.auth.GoogleAccount;
import com.megagym.common.SecretToken;
import com.megagym.common.exception.DuplicateResourceException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.user.AppUser;
import com.megagym.user.UserRepository;

/** Alta de un empleado: el dueño muestra un QR, el empleado entra con Google y queda pendiente de aprobación. */
@Service
@Transactional(readOnly = true)
public class InvitationService {

    private static final Logger log = LoggerFactory.getLogger(InvitationService.class);

    static final Duration DURATION = Duration.ofMinutes(15);

    private final EmployeeInvitationRepository repository;
    private final UserRepository userRepository;
    private final Clock clock;

    public InvitationService(EmployeeInvitationRepository repository, UserRepository userRepository, Clock clock) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Transactional
    public InvitationResponse create(InvitationRequest request) {
        Instant now = clock.instant();
        repository.deleteExpired(now);
        String token = SecretToken.generate();
        Instant expiresAt = now.plus(DURATION);
        String name = request.name().strip().replaceAll("\\s+", " ");
        repository.save(new EmployeeInvitation(name, SecretToken.hash(token), expiresAt));
        return new InvitationResponse(token, expiresAt);
    }

    /** Sin login: lo que ve quien abre el QR. */
    public InvitationPage open(String token) {
        EmployeeInvitation invitation = usable(token, repository::findByTokenHash);
        return new InvitationPage(invitation.getEmployeeName(), invitation.getExpiresAt());
    }

    /**
     * Sin login: registra al empleado con una cuenta de Google ya verificada. Nunca da acceso por sí solo:
     * si el QR lo escaneó otro, el dueño ve un email que no conoce y lo rechaza.
     */
    @Transactional
    public EmployeeResponse accept(String token, GoogleAccount account) {
        EmployeeInvitation invitation = usable(token, repository::findByTokenHashForUpdate);
        String name = invitation.getEmployeeName();

        // username también: es el email con el que se registró, aunque después lo haya cambiado en Google.
        Optional<AppUser> existing = userRepository.findByGoogleSub(account.sub())
                .or(() -> userRepository.findByEmail(account.email()))
                .or(() -> userRepository.findByUsername(account.email()));
        AppUser user;
        if (existing.isPresent()) {
            user = existing.get();
            if (!user.canBeInvitedWith(account.sub())) {
                // La invitación no se gasta: puede ser un empleado que eligió la cuenta equivocada.
                throw new DuplicateResourceException("Esa cuenta de Google ya está registrada. Iniciá sesión o elegí otra.");
            }
            user.requestAccess(name); // había perdido el acceso, o lo invitaron dos veces
        } else {
            user = userRepository.save(AppUser.pendingEmployee(name, account.email(), account.sub()));
        }
        invitation.markUsed(clock.instant());
        log.info("El empleado {} espera aprobación.", user.getId());
        return EmployeeResponse.from(user);
    }

    /** Vencido, usado o inventado: el mismo mensaje, para no dar pistas a quien prueba códigos. */
    private EmployeeInvitation usable(String token, Function<String, Optional<EmployeeInvitation>> finder) {
        return Optional.of(token)
                .filter(SecretToken::isWellFormed)
                .flatMap(valid -> finder.apply(SecretToken.hash(valid)))
                .filter(invitation -> invitation.isUsable(clock.instant()))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Esta invitación venció o ya se usó. Pedile otra al dueño del gimnasio."));
    }
}
