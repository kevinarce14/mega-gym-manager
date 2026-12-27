package com.megagym.member;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.DuplicateResourceException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberBillingService;

/**
 * Lógica de negocio de socios (sección 5.1 de CLAUDE.md).
 *
 * @Transactional(readOnly = true) a nivel de clase: todos los métodos corren dentro de una
 * transacción de solo lectura, salvo los que la redefinen con @Transactional (escritura).
 */
@Service
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository repository;
    private final MemberDeactivationRepository deactivationRepository;
    private final MemberPhotoRepository photoRepository;
    private final MemberBillingService billingService;
    private final Clock clock;

    public MemberService(MemberRepository repository, MemberDeactivationRepository deactivationRepository,
            MemberPhotoRepository photoRepository, MemberBillingService billingService, Clock clock) {
        this.repository = repository;
        this.deactivationRepository = deactivationRepository;
        this.photoRepository = photoRepository;
        this.billingService = billingService;
        this.clock = clock;
    }

    @Transactional
    public MemberResponse create(MemberRequest request) {
        String dni = normalizeDni(request.dni());
        if (dni != null) {
            repository.findByDni(dni).ifPresent(MemberService::rejectDuplicateDni);
        }

        LocalDate joinedAt = request.joinedAt() != null ? request.joinedAt() : LocalDate.now(clock);
        Member member = new Member(
                clean(request.firstName()),
                clean(request.lastName()),
                PhoneNumbers.normalize(request.phone()),
                joinedAt);
        applyOptionalFields(member, request, dni);

        return toResponse(repository.save(member));
    }

    /** Lista los socios activos que cumplen los filtros, ordenados por apellido y nombre. */
    public List<MemberSummary> search(MemberFilter filter) {
        Specification<Member> spec = MemberSpecifications.isActive();
        if (filter.search() != null && !filter.search().isBlank()) {
            spec = spec.and(MemberSpecifications.matchesSearch(filter.search()));
        }
        if (filter.incomplete()) {
            spec = spec.and(MemberSpecifications.isIncomplete());
        }
        List<Member> members = repository.findAll(spec);
        Map<Long, MemberBilling> billings = billingService.of(members);

        // El estado y la deuda no están en la tabla de socios: se calculan y se filtran acá.
        return members.stream()
                .map(member -> MemberSummary.from(member, billings.get(member.getId())))
                .filter(member -> filter.status() == null || member.billing().status() == filter.status())
                .filter(member -> !filter.withDebt() || member.billing().hasDebt())
                .sorted(MemberSummary.byName())
                .toList();
    }

    public MemberResponse get(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional
    public MemberResponse update(Long id, MemberRequest request) {
        Member member = findActive(id);

        String dni = normalizeDni(request.dni());
        if (dni != null) {
            repository.findByDniAndIdNot(dni, id).ifPresent(MemberService::rejectDuplicateDni);
        } else if (member.getDni() != null) {
            throw new BusinessRuleException("El DNI es obligatorio: se puede corregir, pero no borrar.");
        }

        member.setFirstName(clean(request.firstName()));
        member.setLastName(clean(request.lastName()));
        member.setPhone(PhoneNumbers.normalize(request.phone()));
        if (request.joinedAt() != null) {
            member.setJoinedAt(request.joinedAt());
        }
        applyOptionalFields(member, request, dni);
        if (member.isHasPhoto() && !member.isPhotoConsent()) { // retiró su consentimiento: la foto no se puede conservar
            photoRepository.deleteById(id);
            member.setHasPhoto(false);
        }

        // No hace falta repository.save(): la entidad está "administrada" por JPA dentro de la
        // transacción, y Hibernate detecta los cambios y hace el UPDATE solo (dirty checking).
        // flush() adelanta ese UPDATE a este momento, para que @UpdateTimestamp actualice
        // updatedAt ANTES de armar la respuesta (si no, se devolvería la hora anterior).
        repository.flush();
        return toResponse(member);
    }

    /** Baja lógica: el socio deja de aparecer, pero sus cuotas y pagos se conservan. */
    @Transactional
    public void deactivate(Long id) {
        Member member = findActive(id);
        member.deactivate();
        deactivationRepository.save(new MemberDeactivation(member, LocalDate.now(clock)));
    }

    /**
     * Reactiva a un socio dado de baja, con los datos y pagos que tenía. Si ya estaba activo no hace
     * nada: así, tocar dos veces el botón no da error (operación idempotente).
     */
    @Transactional
    public MemberResponse reactivate(Long id) {
        Member member = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un socio con id " + id + "."));
        member.reactivate();
        deactivationRepository.findByMemberIdAndReactivatedOnIsNull(id)
                .ifPresent(deactivation -> deactivation.reactivatedOn(LocalDate.now(clock)));
        repository.flush(); // igual que en update(): para devolver updatedAt al día
        return toResponse(member);
    }

    // ----------------------------------------------------------------- auxiliares

    private MemberResponse toResponse(Member member) {
        return MemberResponse.from(member, billingService.of(member));
    }

    private Member findActive(Long id) {
        return repository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un socio activo con id " + id + "."));
    }

    private void applyOptionalFields(Member member, MemberRequest request, String dni) {
        member.setDni(dni);
        member.setBirthDate(request.birthDate());
        member.setEmail(emptyToNull(request.email()) == null ? null : request.email().trim().toLowerCase());
        member.setNotes(emptyToNull(request.notes()));
        member.setPhotoConsent(Boolean.TRUE.equals(request.photoConsent())); // null -> false
    }

    /** Acepta "30.111.222" o "30 111 222" y devuelve "30111222". Vacío = sin DNI. */
    static String normalizeDni(String input) {
        String value = emptyToNull(input);
        if (value == null) {
            return null;
        }
        String digits = value.replaceAll("[.\\s-]", "");
        if (!digits.matches("\\d{7,8}")) {
            throw new BusinessRuleException("El DNI tiene que tener 7 u 8 números, sin letras.");
        }
        return digits;
    }

    /** Quita espacios de los extremos y deja un solo espacio entre palabras. */
    private static String clean(String value) {
        return value.trim().replaceAll("\\s+", " ");
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void rejectDuplicateDni(Member existing) {
        if (!existing.isActive()) {
            throw new InactiveMemberException(existing);
        }
        throw new DuplicateResourceException("Ya existe un socio con el DNI " + existing.getDni() + ".");
    }
}
