package com.megagym.fee;

import java.math.BigDecimal;
import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;

/** Situación de un socio con sus cuotas. Se calcula en el momento, no se guarda. */
public record MemberBilling(
        MemberStatus status,
        String statusLabel,
        @Schema(description = "Vencimiento de la última cuota; null si nunca pagó")
        LocalDate dueDate,
        @Schema(description = "Suma de los saldos pendientes. Mayor a cero = con deuda")
        BigDecimal balance) {

    /** Etiqueta "Con deuda": es independiente del estado. */
    public boolean hasDebt() {
        return balance.signum() > 0;
    }
}
