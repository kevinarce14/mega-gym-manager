package com.megagym.health;

import java.time.OffsetDateTime;

/**
 * DTO de respuesta de GET /api/health.
 *
 * @param status        UP si la base responde, DOWN si no
 * @param database      motor y versión de la base, o el motivo del error
 * @param schemaVersion última migración de Flyway aplicada
 * @param serverTime    fecha y hora actual en Argentina
 */
public record HealthResponse(
        Status status,
        String database,
        String schemaVersion,
        OffsetDateTime serverTime) {

    public enum Status { UP, DOWN }
}
