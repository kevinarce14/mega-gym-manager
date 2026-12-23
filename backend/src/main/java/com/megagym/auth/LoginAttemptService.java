package com.megagym.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Protección contra fuerza bruta: después de varios intentos fallidos seguidos, el usuario queda
 * bloqueado un rato, aunque después ponga la contraseña correcta.
 *
 * Los intentos se guardan en memoria, en un ConcurrentHashMap (un Map seguro para varios hilos:
 * Spring atiende cada request en un hilo distinto, así que dos logins pueden llegar a la vez).
 * Si la aplicación se reinicia, los contadores vuelven a cero: para un solo usuario es suficiente.
 *
 * Se cuenta por nombre de usuario. Contra: alguien que sepa el usuario del dueño podría bloquearlo
 * 15 minutos a propósito. Es un costo aceptable frente a que adivinen la contraseña.
 */
@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    /** Si se acumulan más usuarios que esto (alguien probando nombres al azar), se limpian los viejos. */
    private static final int CLEANUP_THRESHOLD = 1_000;

    private final LoginAttemptProperties properties;
    private final Clock clock;
    private final Map<String, Attempts> attemptsByUsername = new ConcurrentHashMap<>();

    public LoginAttemptService(LoginAttemptProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /** Fallos seguidos de un usuario y, si corresponde, hasta cuándo está bloqueado. */
    private record Attempts(int failures, Instant lastFailure, Instant lockedUntil) {
    }

    /** Lanza TooManyLoginAttemptsException si el usuario está bloqueado. */
    public void checkNotBlocked(String username) {
        Attempts attempts = attemptsByUsername.get(username);
        Instant now = clock.instant();
        if (attempts != null && attempts.lockedUntil() != null && now.isBefore(attempts.lockedUntil())) {
            throw new TooManyLoginAttemptsException(Duration.between(now, attempts.lockedUntil()));
        }
    }

    public void loginFailed(String username) {
        Instant now = clock.instant();
        // compute() actualiza la entrada de forma atómica: dos fallos simultáneos no pisan el contador.
        Attempts updated = attemptsByUsername.compute(username, (key, previous) -> {
            int failures = isStillCounting(previous, now) ? previous.failures() + 1 : 1;
            Instant lockedUntil = failures >= properties.maxFailures() ? now.plus(properties.lockDuration()) : null;
            return new Attempts(failures, now, lockedUntil);
        });
        if (updated.lockedUntil() != null && updated.failures() == properties.maxFailures()) {
            log.warn("Usuario \"{}\" bloqueado por {} intentos fallidos de inicio de sesión.", username,
                    updated.failures());
        }
        if (attemptsByUsername.size() > CLEANUP_THRESHOLD) {
            attemptsByUsername.values().removeIf(attempts -> !isStillCounting(attempts, now));
        }
    }

    public void loginSucceeded(String username) {
        attemptsByUsername.remove(username);
    }

    /**
     * Los fallos siguen contando si el último fue hace menos de lockDuration y no venció un bloqueo.
     * Así, un error cada tanto (un dedo que se equivoca) nunca llega a bloquear.
     */
    private boolean isStillCounting(Attempts attempts, Instant now) {
        if (attempts == null) {
            return false;
        }
        if (attempts.lockedUntil() != null) {
            return now.isBefore(attempts.lockedUntil());
        }
        return now.isBefore(attempts.lastFailure().plus(properties.lockDuration()));
    }
}
