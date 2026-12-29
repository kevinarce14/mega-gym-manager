package com.megagym.member;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

/** Lo que ve quien abre el enlace. Del socio va solo el nombre: esta página no tiene login. */
public record ConsentPage(
        String firstName,
        @Schema(description = "true = tiene que aceptar un adulto, con su nombre y su DNI")
        boolean minor,
        String gymName,
        int noticeVersion,
        @Schema(description = "Texto del aviso. Los párrafos están separados por una línea vacía")
        String notice,
        Instant expiresAt) {
}
