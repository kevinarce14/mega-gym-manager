package com.megagym.auth;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

/** Test unitario con un reloj que avanza a mano: se prueba el bloqueo de 15 minutos sin esperar. */
class LoginAttemptServiceTest {

    /** Reloj de test: arranca en una fecha fija y avanza solo cuando el test lo pide. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-23T12:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private final MutableClock clock = new MutableClock();
    private final LoginAttemptService service =
            new LoginAttemptService(new LoginAttemptProperties(5, Duration.ofMinutes(15)), clock);

    private void fail(String username, int times) {
        for (int i = 0; i < times; i++) {
            service.loginFailed(username);
        }
    }

    @Test
    void cuatroFallosNoBloquean() {
        fail("admin", 4);

        assertThatCode(() -> service.checkNotBlocked("admin")).doesNotThrowAnyException();
    }

    @Test
    void elQuintoFalloBloqueaQuinceMinutos() {
        fail("admin", 5);

        assertThatThrownBy(() -> service.checkNotBlocked("admin"))
                .isInstanceOf(TooManyLoginAttemptsException.class)
                .hasMessage("Demasiados intentos fallidos. Probá de nuevo en 15 minutos.")
                .extracting(e -> ((TooManyLoginAttemptsException) e).getRetryAfter())
                .isEqualTo(Duration.ofMinutes(15));
    }

    @Test
    void elMensajeRedondeaLosMinutosParaArriba() {
        fail("admin", 5);
        clock.advance(Duration.ofMinutes(14).plusSeconds(30));

        assertThatThrownBy(() -> service.checkNotBlocked("admin"))
                .hasMessage("Demasiados intentos fallidos. Probá de nuevo en 1 minuto.");
    }

    @Test
    void pasadoElBloqueoPuedeVolverAIntentarYElContadorArrancaDeCero() {
        fail("admin", 5);
        clock.advance(Duration.ofMinutes(15));

        assertThatCode(() -> service.checkNotBlocked("admin")).doesNotThrowAnyException();
        fail("admin", 4);
        assertThatCode(() -> service.checkNotBlocked("admin")).doesNotThrowAnyException();
    }

    @Test
    void unLoginCorrectoReiniciaElContador() {
        fail("admin", 4);
        service.loginSucceeded("admin");
        fail("admin", 4);

        assertThatCode(() -> service.checkNotBlocked("admin")).doesNotThrowAnyException();
    }

    @Test
    void losFallosEspaciadosNoSeAcumulan() {
        // Un error cada 20 minutos: nunca hay 5 seguidos dentro de la ventana de 15.
        for (int i = 0; i < 10; i++) {
            service.loginFailed("admin");
            clock.advance(Duration.ofMinutes(20));
        }

        assertThatCode(() -> service.checkNotBlocked("admin")).doesNotThrowAnyException();
    }

    @Test
    void elBloqueoEsPorUsuario() {
        fail("admin", 5);

        assertThatCode(() -> service.checkNotBlocked("otro")).doesNotThrowAnyException();
        assertThatThrownBy(() -> service.checkNotBlocked("admin")).isInstanceOf(TooManyLoginAttemptsException.class);
    }
}
