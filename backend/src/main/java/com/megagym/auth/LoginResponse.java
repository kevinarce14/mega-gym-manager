package com.megagym.auth;

import java.time.Instant;

import com.megagym.user.Role;

/**
 * Respuesta de un login correcto.
 *
 * @param accessToken el JWT: el frontend lo manda en cada request como "Authorization: Bearer <token>"
 * @param tokenType   siempre "Bearer"
 * @param expiresAt   cuándo vence la sesión (después hay que volver a iniciar sesión)
 * @param username    usuario que inició sesión
 * @param name        cómo se lo saluda: "Juan Pérez", o su usuario si no tiene nombre cargado
 * @param role        su rol: el frontend lo usa para no mostrar lo que no puede usar
 */
public record LoginResponse(String accessToken, String tokenType, Instant expiresAt, String username,
        String name, Role role) {
}
