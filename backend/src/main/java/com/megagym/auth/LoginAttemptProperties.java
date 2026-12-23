package com.megagym.auth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Límite de intentos de login: bloque "megagym.security.login-attempts" de application.yml.
 *
 * @param maxFailures  intentos fallidos seguidos que bloquean al usuario
 * @param lockDuration cuánto dura el bloqueo. También es la ventana: los fallos más viejos que esto se olvidan.
 */
@Validated
@ConfigurationProperties("megagym.security.login-attempts")
public record LoginAttemptProperties(
        @Min(1) @DefaultValue("5") int maxFailures,
        @NotNull @DefaultValue("15m") Duration lockDuration) {
}
