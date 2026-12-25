package com.megagym.reminder;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/** Recordatorio que se está por enviar. */
public record ReminderRequest(
        @Schema(example = "1")
        @NotNull(message = "El socio es obligatorio")
        Long memberId,

        @Schema(description = "BEFORE = por vencer, DUE = vence hoy, OVERDUE = vencida, BALANCE = saldo pendiente")
        @NotNull(message = "El tipo de recordatorio es obligatorio")
        ReminderType type) {
}
