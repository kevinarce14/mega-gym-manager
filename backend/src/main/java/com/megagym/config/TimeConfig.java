package com.megagym.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de fecha y hora de la aplicación.
 *
 * Toda la app obtiene "hoy" y "ahora" a partir de este Clock, nunca con LocalDate.now() a secas:
 * - Usa siempre la hora de Argentina, aunque el servidor (Render) esté en UTC.
 * - En los tests se puede reemplazar por un reloj fijo (Clock.fixed) para probar vencimientos.
 */
@Configuration
public class TimeConfig {

    public static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");

    @Bean
    public Clock clock() {
        return Clock.system(ZONE);
    }
}
