package com.megagym.security;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Orígenes (dominios del frontend) que pueden llamar a la API desde el navegador:
 * bloque "megagym.security.cors" de application.yml (variable CORS_ALLOWED_ORIGINS).
 *
 * Varios orígenes se separan con comas: Spring convierte "a,b" en una List de dos elementos.
 * Un origen es esquema + dominio + puerto, sin barra final: https://megagym.vercel.app
 *
 * @param allowedOrigins orígenes permitidos
 */
@ConfigurationProperties("megagym.security.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : allowedOrigins.stream()
                .map(String::strip)
                .filter(origin -> !origin.isEmpty())
                .toList();
        if (allowedOrigins.contains("*")) {
            throw new IllegalStateException("CORS_ALLOWED_ORIGINS no puede ser \"*\": indicá el dominio del frontend.");
        }
    }
}
