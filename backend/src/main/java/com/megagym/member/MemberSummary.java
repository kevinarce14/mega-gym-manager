package com.megagym.member;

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

    static MemberSummary from(Member member, MemberBilling billing) {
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
