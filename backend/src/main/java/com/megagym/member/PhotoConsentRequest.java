package com.megagym.member;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/** Lo que registra el dueño: el socio firmó la hoja, no quiso foto o retiró su permiso. */
public record PhotoConsentRequest(

        @Schema(description = "true = firmó la hoja; false = no quiere foto (si tenía una, se borra)")
        @NotNull(message = "Indicá si el socio aceptó")
        Boolean accepted,

        @Schema(description = "Fecha de la firma. Si no se envía, hoy")
        @PastOrPresent(message = "La fecha de la firma no puede ser futura")
        LocalDate signedOn,

        @Schema(description = "Adulto que firmó por un menor. Obligatorio si el socio es menor de 18")
        @Size(max = 160, message = "El nombre del adulto es demasiado largo")
        String guardianName,

        @Size(max = 12, message = "El DNI del adulto es demasiado largo")
        String guardianDni) {
}
