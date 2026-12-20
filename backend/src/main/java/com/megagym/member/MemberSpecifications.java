package com.megagym.member;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/**
 * Filtros reutilizables para buscar socios. Cada Specification es una condición WHERE
 * que se puede combinar con and()/or() según los filtros que lleguen.
 */
final class MemberSpecifications {

    private static final char ESCAPE = '\\';

    private MemberSpecifications() {
    }

    /** WHERE active = true */
    static Specification<Member> isActive() {
        return (root, query, cb) -> cb.isTrue(root.get("active"));
    }

    /** WHERE dni IS NULL (registro incompleto) */
    static Specification<Member> isIncomplete() {
        return (root, query, cb) -> cb.isNull(root.get("dni"));
    }

    /**
     * Búsqueda por nombre, apellido o DNI, sin importar tildes, mayúsculas ni el orden de las palabras.
     * "juan perez" -> (nombre, apellido o DNI contiene "juan") AND (nombre, apellido o DNI contiene "perez")
     */
    static Specification<Member> matchesSearch(String search) {
        List<String> terms = Arrays.stream(normalize(search).split("\\s+"))
                .filter(term -> !term.isBlank())
                .toList();

        return (root, query, cb) -> cb.and(terms.stream()
                .map(term -> termMatches(root, cb, term))
                .toArray(Predicate[]::new));
    }

    private static Predicate termMatches(Root<Member> root, CriteriaBuilder cb, String term) {
        String pattern = "%" + escapeLike(term) + "%";
        Predicate byName = cb.or(
                cb.like(unaccentLower(cb, root.get("firstName")), pattern, ESCAPE),
                cb.like(unaccentLower(cb, root.get("lastName")), pattern, ESCAPE));

        // El DNI se busca sin puntos: "30.111" -> "30111"
        String digits = term.replace(".", "");
        if (digits.matches("\\d+")) {
            return cb.or(byName, cb.like(root.get("dni"), "%" + digits + "%"));
        }
        return byName;
    }

    /** lower(unaccent(columna)): usa la extensión unaccent de PostgreSQL (migración V1). */
    private static Expression<String> unaccentLower(CriteriaBuilder cb, Expression<String> column) {
        return cb.lower(cb.function("unaccent", String.class, column));
    }

    /** Lo mismo del lado de Java para el texto buscado: "Martín" -> "martin". */
    static String normalize(String text) {
        String withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return withoutAccents.toLowerCase().trim();
    }

    /** Evita que un "%" o "_" escrito por el usuario funcione como comodín de LIKE. */
    private static String escapeLike(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
