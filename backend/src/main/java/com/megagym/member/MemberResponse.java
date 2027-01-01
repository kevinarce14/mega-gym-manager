package com.megagym.member;

import java.time.Instant;
import java.time.LocalDate;

import com.megagym.fee.MemberBilling;

import io.swagger.v3.oas.annotations.media.Schema;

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
        @Schema(description = "Lo que decidió sobre su foto; null si todavía no se le preguntó")
        PhotoConsentResponse photoConsent,
        LocalDate joinedAt,
        boolean active,
        boolean incomplete,
        MemberBilling billing,
        @Schema(description = "Quién lo registró; null si es anterior a que se guardara este dato")
        String registeredBy,
        Instant createdAt,
        Instant updatedAt) {

    static MemberResponse from(Member member, PhotoConsentResponse photoConsent, MemberBilling billing) {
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
                photoConsent,
                member.getJoinedAt(),
                member.isActive(),
                member.isIncomplete(),
                billing,
                member.registeredBy(),
                member.getCreatedAt(),
                member.getUpdatedAt());
    }
}
