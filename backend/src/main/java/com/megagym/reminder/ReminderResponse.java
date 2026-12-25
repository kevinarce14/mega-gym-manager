package com.megagym.reminder;

import com.megagym.member.MemberSummary;

import io.swagger.v3.oas.annotations.media.Schema;

/** Un recordatorio listo para enviar, con el socio que lo recibe. */
public record ReminderResponse(
        MemberSummary member,
        ReminderType type,
        String typeLabel,
        String message,
        @Schema(description = "Enlace que abre WhatsApp con el mensaje escrito; null si lo envía el servidor")
        String link,
        @Schema(description = "true = ya se envió hoy")
        boolean sentToday) {
}
