package com.megagym.auth;

/** La cuenta de Google es real, pero no es de un usuario habilitado. Responde 403. */
public class GoogleAccountNotAllowedException extends RuntimeException {

    public GoogleAccountNotAllowedException() {
        super("Tu cuenta de Google no está habilitada en MEGA GYM.");
    }
}
