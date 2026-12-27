package com.megagym.demo;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Opciones de la demo: bloque "megagym.demo" de application-demo.yml.
 *
 * @param reset si es true, al arrancar se borra la base de demo y se carga de nuevo
 * @param phone teléfono que llevan todos los socios. Vacío: números inventados que no existen
 */
@ConfigurationProperties("megagym.demo")
public record DemoProperties(boolean reset, String phone) {
}
