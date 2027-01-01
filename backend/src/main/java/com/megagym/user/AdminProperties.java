package com.megagym.user;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Datos del usuario administrador: bloque "megagym.security.admin" de application.yml,
 * que a su vez lee las variables de entorno ADMIN_USERNAME, ADMIN_PASSWORD, ADMIN_RESET_PASSWORD,
 * ADMIN_EMAIL y ADMIN_NAME.
 *
 * Los valores pueden venir vacíos (por ejemplo, en los tests): AdminInitializer decide qué hacer.
 *
 * @param username      nombre de usuario del dueño
 * @param password      contraseña inicial, en texto plano: solo se usa para calcular el hash al arrancar
 * @param resetPassword si es true, al arrancar se pisa la contraseña guardada con la de la variable de
 *                      entorno. Sirve si el dueño se olvida la contraseña. Hay que volver a ponerlo en false.
 * @param email         cuenta de Google del dueño. Vacío: el administrador no puede entrar con Google
 * @param name          cómo se lo muestra ("Cobró: César"). Vacío: su nombre de usuario
 */
@ConfigurationProperties("megagym.security.admin")
public record AdminProperties(String username, String password, boolean resetPassword, String email,
        String name) {

    public boolean isConfigured() {
        return username != null && !username.isBlank() && password != null && !password.isBlank();
    }

    public boolean hasEmail() {
        return email != null && !email.isBlank();
    }
}
