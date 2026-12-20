package com.megagym.member;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.DuplicateResourceException;
import com.megagym.common.exception.ResourceNotFoundException;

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
    private final Clock clock;

    public MemberService(MemberRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public MemberResponse create(MemberRequest request) {
        String dni = normalizeDni(request.dni());
        if (dni != null && repository.existsByDni(dni)) {
            throw duplicateDni(dni);
        }

        LocalDate joinedAt = request.joinedAt() != null ? request.joinedAt() : LocalDate.now(clock);
        Member member = new Member(
                clean(request.firstName()),
                clean(request.lastName()),
                PhoneNumbers.normalize(request.phone()),
                joinedAt);
        applyOptionalFields(member, request, dni);

        return MemberResponse.from(repository.save(member));
    }

    public MemberResponse get(Long id) {
        return MemberResponse.from(findActive(id));
    }

    @Transactional
    public MemberResponse update(Long id, MemberRequest request) {
        Member member = findActive(id);

        String dni = normalizeDni(request.dni());
        if (dni != null && repository.existsByDniAndIdNot(dni, id)) {
            throw duplicateDni(dni);
        }

        member.setFirstName(clean(request.firstName()));
        member.setLastName(clean(request.lastName()));
        member.setPhone(PhoneNumbers.normalize(request.phone()));
        if (request.joinedAt() != null) {
            member.setJoinedAt(request.joinedAt());
        }
        applyOptionalFields(member, request, dni);

        // No hace falta repository.save(): la entidad está "administrada" por JPA dentro de la
        // transacción, y Hibernate detecta los cambios y hace el UPDATE solo (dirty checking).
        // flush() adelanta ese UPDATE a este momento, para que @UpdateTimestamp actualice
        // updatedAt ANTES de armar la respuesta (si no, se devolvería la hora anterior).
        repository.flush();
        return MemberResponse.from(member);
    }

    /** Baja lógica: el socio deja de aparecer, pero sus cuotas y pagos se conservan. */
    @Transactional
    public void deactivate(Long id) {
        findActive(id).deactivate();
    }

    // ----------------------------------------------------------------- auxiliares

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

    private static DuplicateResourceException duplicateDni(String dni) {
        return new DuplicateResourceException("Ya existe un socio con el DNI " + dni + ".");
    }
}
