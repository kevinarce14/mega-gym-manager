package com.megagym.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Respuesta de quien abrió el enlace. Para decir que no, alcanza con accepted = false. */
public record ConsentAnswer(

        @NotNull(message = "Indicá si aceptás")
        Boolean accepted,

        @Schema(description = "DNI de quien acepta: el del socio, o el del adulto si es menor")
        @Size(max = 12, message = "El DNI es demasiado largo")
        String dni,

        @Schema(description = "Nombre y apellido del adulto, si el socio es menor")
        @Size(max = 160, message = "El nombre es demasiado largo")
        String guardianName,

        @Schema(description = "Versión del aviso que leyó")
        @NotNull(message = "Falta la versión del aviso")
        Integer noticeVersion) {
}
