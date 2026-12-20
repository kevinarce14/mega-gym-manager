package com.megagym.member;

import java.text.Collator;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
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

    private static final Locale SPANISH = Locale.forLanguageTag("es-AR");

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

    /**
     * Lista los socios activos ordenados por apellido y nombre.
     *
     * @param search     texto libre (nombre, apellido o DNI); vacío = sin filtro
     * @param incomplete true = solo los que no tienen DNI cargado
     */
    public List<MemberSummary> search(String search, boolean incomplete) {
        Specification<Member> spec = MemberSpecifications.isActive();
        if (search != null && !search.isBlank()) {
            spec = spec.and(MemberSpecifications.matchesSearch(search));
        }
        if (incomplete) {
            spec = spec.and(MemberSpecifications.isIncomplete());
        }
        // Se ordena en Java y no con ORDER BY: el orden de PostgreSQL depende de la "collation" de la
        // base (en Docker y Neon compara bytes y manda "Álvarez" al final). El Collator en español
        // pone Á junto a A y la Ñ entre la N y la O. Con ~200 socios, ordenar en memoria es instantáneo.
        Collator spanish = Collator.getInstance(SPANISH);
        spanish.setStrength(Collator.PRIMARY); // ignora tildes y mayúsculas (la Ñ sigue siendo otra letra)
        Comparator<MemberSummary> byName = Comparator
                .comparing(MemberSummary::lastName, spanish)
                .thenComparing(MemberSummary::firstName, spanish);

        return repository.findAll(spec).stream()
                .map(MemberSummary::from)
                .sorted(byName)
                .toList();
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
