package com.megagym.employee;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

public record InvitationResponse(
        @Schema(description = "Código para armar el QR. Se muestra una sola vez: la base guarda solo su hash")
        String token,
        Instant expiresAt) {
}
