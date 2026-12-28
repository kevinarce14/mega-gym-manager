package com.megagym.report;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import com.megagym.member.Member;

import io.swagger.v3.oas.annotations.media.Schema;

/** Altas, reactivaciones y bajas de un mes. */
public record MembersMovementReport(
        @Schema(type = "string", example = "2026-12")
        YearMonth month,
        @Schema(description = "Socios nuevos, según su fecha de alta")
        List<Movement> joined,
        @Schema(description = "Socios dados de baja que volvieron")
        List<Movement> returned,
        @Schema(description = "Socios dados de baja")
        List<Movement> left) {

    public record Movement(
            Long memberId,
            String firstName,
            String lastName,
            LocalDate date,
            @Schema(description = "false = hoy está dado de baja, así que no tiene ficha para abrir")
            boolean active,
            @Schema(description = "true = hasta hoy no tiene ningún pago válido")
            boolean neverPaid) {

        static Movement of(Member member, LocalDate date, boolean neverPaid) {
            return new Movement(member.getId(), member.getFirstName(), member.getLastName(), date,
                    member.isActive(), neverPaid);
        }
    }
}
