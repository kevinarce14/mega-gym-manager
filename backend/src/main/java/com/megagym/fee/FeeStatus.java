package com.megagym.fee;

/** Situación de una cuota según sus pagos. A diferencia de MemberStatus, se guarda en la base. */
public enum FeeStatus {

    /** Pagada por completo. */
    PAID,

    /** Tiene saldo pendiente. Igual habilita al socio hasta su vencimiento. */
    PARTIAL,

    /** Todos sus pagos se anularon: se conserva en el historial, pero no habilita ni genera deuda. */
    VOIDED
}
