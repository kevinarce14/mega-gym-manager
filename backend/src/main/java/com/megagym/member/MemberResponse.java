package com.megagym.member;

import java.time.Instant;
import java.time.LocalDate;

import com.megagym.fee.MemberBilling;

/** Datos de un socio que devuelve la API. Nunca se expone la entidad JPA directamente. */
public record MemberResponse(
        Long id,
        String firstName,
        String lastName,
        String phone,
        String dni,
        LocalDate birthDate,
        String email,
        String notes,
        boolean hasPhoto,
        boolean photoConsent,
        LocalDate joinedAt,
        boolean active,
        boolean incomplete,
        MemberBilling billing,
        Instant createdAt,
        Instant updatedAt) {

    static MemberResponse from(Member member, MemberBilling billing) {
        return new MemberResponse(
                member.getId(),
                member.getFirstName(),
                member.getLastName(),
                member.getPhone(),
                member.getDni(),
                member.getBirthDate(),
                member.getEmail(),
                member.getNotes(),
                member.isHasPhoto(),
                member.isPhotoConsent(),
                member.getJoinedAt(),
                member.isActive(),
                member.isIncomplete(),
                billing,
                member.getCreatedAt(),
                member.getUpdatedAt());
    }
}
