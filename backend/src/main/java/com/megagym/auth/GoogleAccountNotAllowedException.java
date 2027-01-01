package com.megagym.auth;

/** La cuenta de Google es real, pero no es de un usuario habilitado. Responde 403. */
public class GoogleAccountNotAllowedException extends RuntimeException {

    private GoogleAccountNotAllowedException(String message) {
        super(message);
    }

    static GoogleAccountNotAllowedException notRegistered() {
        return new GoogleAccountNotAllowedException("Tu cuenta de Google no está habilitada en MEGA GYM.");
    }

    static GoogleAccountNotAllowedException pending() {
        return new GoogleAccountNotAllowedException("Todavía falta que el dueño apruebe tu acceso.");
    }
}
