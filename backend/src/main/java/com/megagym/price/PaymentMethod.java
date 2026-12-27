package com.megagym.price;

/**
 * Medio de pago. Define el precio de la cuota (sección 5.2) y se registra en cada pago.
 *
 * El orden es el de las pantallas y reportes: del medio más usado al menos usado.
 *
 * En la base se guarda el NOMBRE de la constante ("CASH"), no su posición, gracias a
 * @Enumerated(EnumType.STRING) en las entidades. Así agregar o reordenar valores no rompe datos viejos.
 */
public enum PaymentMethod {

    CASH("Efectivo"),
    MERCADO_PAGO("Mercado Pago"),
    TRANSFER("Transferencia");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    /** Nombre en español para los mensajes al usuario. */
    public String label() {
        return label;
    }
}
