package com.megagym.member;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

import com.megagym.fee.MemberBilling;

/**
 * Versión resumida de un socio para la lista y el buscador.
 * Lleva solo lo que se muestra en cada fila.
 */
public record MemberSummary(
        Long id,
        String firstName,
        String lastName,
        String phone,
        String dni,
        boolean hasPhoto,
        boolean incomplete,
        MemberBilling billing) {

    private static final Locale SPANISH = Locale.forLanguageTag("es-AR");

    /**
     * Orden por apellido y nombre. Se ordena en Java y no con ORDER BY: el orden de PostgreSQL depende de la
     * "collation" de la base (en Docker y Neon compara bytes y manda "Álvarez" al final). El Collator en español
     * pone Á junto a A y la Ñ entre la N y la O. Con ~200 socios, ordenar en memoria es instantáneo.
     */
    public static Comparator<MemberSummary> byName() {
        Collator spanish = Collator.getInstance(SPANISH);
        spanish.setStrength(Collator.PRIMARY); // ignora tildes y mayúsculas (la Ñ sigue siendo otra letra)
        return Comparator
                .comparing(MemberSummary::lastName, spanish)
                .thenComparing(MemberSummary::firstName, spanish);
    }

    public static MemberSummary from(Member member, MemberBilling billing) {
        return new MemberSummary(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.getPhone(),
                member.getDni(),
                member.isHasPhoto(),
                member.isIncomplete(),
                billing);
    }
}
