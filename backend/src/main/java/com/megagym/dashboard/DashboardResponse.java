package com.megagym.dashboard;

import java.util.List;

import com.megagym.reminder.ReminderResponse;

import io.swagger.v3.oas.annotations.media.Schema;

/** Datos del panel de inicio. Solo cuenta socios activos (no dados de baja). */
public record DashboardResponse(
        MemberCounts members,
        List<ReminderResponse> reminders) {

    /**
     * Cada socio está en un solo estado: los cuatro primeros suman el total.
     * withDebt e incomplete son etiquetas aparte, y se superponen con el estado.
     */
    public record MemberCounts(
            long upToDate,
            long dueSoon,
            long overdue,
            long inactive,
            @Schema(description = "Con saldo pendiente, en cualquier estado")
            long withDebt,
            @Schema(description = "Sin DNI cargado, en cualquier estado")
            long incomplete) {
    }
}
