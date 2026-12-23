package com.megagym.auth;

import java.time.Instant;

/**
 * Respuesta de un login correcto.
 *
 * @param accessToken el JWT: el frontend lo manda en cada request como "Authorization: Bearer <token>"
 * @param tokenType   siempre "Bearer"
 * @param expiresAt   cuándo vence la sesión (después hay que volver a iniciar sesión)
 * @param username    usuario que inició sesión
 */
public record LoginResponse(String accessToken, String tokenType, Instant expiresAt, String username) {
}
