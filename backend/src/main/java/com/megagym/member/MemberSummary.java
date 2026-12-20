package com.megagym.member;

/**
 * Versión resumida de un socio para la lista y el buscador.
 * Lleva solo lo que se muestra en cada fila (en la Etapa 3 se suman el estado y el vencimiento).
 */
public record MemberSummary(
        Long id,
        String firstName,
        String lastName,
        String phone,
        String dni,
        boolean hasPhoto,
        boolean incomplete) {

    static MemberSummary from(Member member) {
        return new MemberSummary(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.getPhone(),
                member.getDni(),
                member.isHasPhoto(),
                member.isIncomplete());
    }
}
