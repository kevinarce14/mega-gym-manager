package com.megagym.reminder;

/** Motivo de un recordatorio. Cada uno tiene su propia plantilla de mensaje. */
public enum ReminderType {

    BEFORE("Por vencer"),
    DUE("Vence hoy"),
    OVERDUE("Cuota vencida"),
    BALANCE("Saldo pendiente");

    private final String label;

    ReminderType(String label) {
        this.label = label;
    }

    /** Los de vencimiento se envían una sola vez por cuota; el de saldo se puede repetir. */
    public boolean isOncePerFee() {
        return this != BALANCE;
    }

    /** Nombre en español para mostrar al usuario. */
    public String label() {
        return label;
    }
}
