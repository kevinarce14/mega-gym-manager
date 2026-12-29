package com.megagym.member;

import java.time.Instant;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/** Una decisión del socio sobre su foto. */
public record PhotoConsentResponse(
        @Schema(description = "false = no quiso foto, o retiró su permiso")
        boolean accepted,
        LocalDate decidedOn,
        @Schema(description = "PAPER = firmó la hoja, DIGITAL = desde su teléfono; null si no aceptó")
        ConsentMethod method,
        @Schema(description = "Versión del aviso que aceptó")
        Integer noticeVersion,
        String guardianName,
        String guardianDni,
        Instant createdAt) {

    static PhotoConsentResponse from(PhotoConsent consent) {
        return new PhotoConsentResponse(consent.isAccepted(), consent.getDecidedOn(), consent.getMethod(),
                consent.getNoticeVersion(), consent.getGuardianName(), consent.getGuardianDni(), consent.getCreatedAt());
    }
}
