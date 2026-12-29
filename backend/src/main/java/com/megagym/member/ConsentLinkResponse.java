package com.megagym.member;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

public record ConsentLinkResponse(
        @Schema(description = "Código para armar el enlace. Se muestra una sola vez: la base guarda solo su hash")
        String token,
        boolean minor,
        Instant expiresAt) {
}
