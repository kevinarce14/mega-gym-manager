package com.megagym.fee;

/** Desde cuándo arranca la cuota de un socio que paga atrasado (sección 5.3; a confirmar con el dueño). */
public enum LateFeeStart {

    /** Desde el día en que paga: no se le cobran los días que no vino. */
    PAYMENT_DATE,

    /** Desde el vencimiento anterior: conserva su día de pago de siempre. */
    PREVIOUS_DUE_DATE
}
