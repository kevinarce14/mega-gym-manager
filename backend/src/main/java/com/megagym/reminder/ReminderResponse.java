package com.megagym.reminder;

import java.time.LocalDate;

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
        @Schema(description = "Día en que se envió; null si todavía no. Los de vencimiento se envían una vez por cuota; "
                + "el de saldo se puede repetir, y solo se informa si se envió hoy")
        LocalDate sentOn) {
}
