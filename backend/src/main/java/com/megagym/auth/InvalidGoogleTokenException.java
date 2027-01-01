package com.megagym.auth;

import org.springframework.security.core.AuthenticationException;

/** El token de Google es falso, está vencido o es de otra aplicación. Responde 401. */
public class InvalidGoogleTokenException extends AuthenticationException {

    public InvalidGoogleTokenException(String message) {
        super(message);
    }

    public InvalidGoogleTokenException(String message, Throwable cause) {
        super(message, cause);
    }
}
