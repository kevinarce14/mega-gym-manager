package com.megagym.fee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Motivo para anular un pago cargado por error. */
public record VoidPaymentRequest(

        @NotBlank(message = "Indicá el motivo de la anulación")
        @Size(max = 255, message = "El motivo no puede superar los 255 caracteres")
        String reason) {
}
