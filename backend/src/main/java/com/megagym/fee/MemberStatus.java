package com.megagym.fee;

/**
 * Estado de un socio según el vencimiento de su última cuota (sección 5.4).
 * Se calcula en el momento y nunca se guarda: cambia solo con el paso de los días.
 *
 * "Con deuda" no está acá porque es una etiqueta aparte: un socio puede estar al día y tener deuda.
 */
public enum MemberStatus {

    UP_TO_DATE("Al día"),
    DUE_SOON("Por vencer"),
    OVERDUE("Vencido"),
    INACTIVE("Inactivo");

    private final String label;

    MemberStatus(String label) {
        this.label = label;
    }

    /** Nombre en español para mostrar al usuario. */
    public String label() {
        return label;
    }
}
