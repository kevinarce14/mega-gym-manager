package com.megagym.demo;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Opciones de la demo: bloque "megagym.demo" de application-demo.yml.
 *
 * @param online demo publicada en internet: se carga de nuevo en cada arranque y no permite cambiar la
 *               contraseña ni subir fotos (ver DemoRestrictions)
 * @param reset si es true, al arrancar se borra la base de demo y se carga de nuevo
 * @param phone teléfono que llevan todos los socios. Vacío: números inventados que no existen
 */
@ConfigurationProperties("megagym.demo")
public record DemoProperties(boolean online, boolean reset, String phone) {

    boolean startsFromScratch() {
        return online || reset;
    }
}
