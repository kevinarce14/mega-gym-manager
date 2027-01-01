package com.megagym.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del inicio con Google: bloque "megagym.security.google" de application.yml.
 *
 * @param clientId identifica a MEGA GYM ante Google (GOOGLE_CLIENT_ID). No es secreto. Vacío: el inicio
 *                 con Google queda apagado y se entra con usuario y contraseña.
 */
@ConfigurationProperties("megagym.security.google")
public record GoogleProperties(String clientId) {

    public GoogleProperties {
        clientId = clientId == null ? "" : clientId.strip();
    }

    public boolean isConfigured() {
        return !clientId.isEmpty();
    }
}
