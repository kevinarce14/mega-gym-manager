package com.megagym.auth;

import java.time.Duration;

/** El usuario está bloqueado temporalmente por demasiados intentos fallidos. Se responde 429. */
public class TooManyLoginAttemptsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyLoginAttemptsException(Duration retryAfter) {
        super(message(retryAfter));
        this.retryAfter = retryAfter;
    }

    /** Cuánto falta para poder intentar de nuevo. */
    public Duration getRetryAfter() {
        return retryAfter;
    }

    private static String message(Duration retryAfter) {
        // Redondea para arriba: si faltan 30 segundos dice "1 minuto", nunca "0 minutos".
        long minutes = Math.max(1, (retryAfter.toSeconds() + 59) / 60);
        return "Demasiados intentos fallidos. Probá de nuevo en " + minutes + (minutes == 1 ? " minuto." : " minutos.");
    }
}
