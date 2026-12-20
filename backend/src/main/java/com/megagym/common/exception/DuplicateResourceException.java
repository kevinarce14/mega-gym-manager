package com.megagym.common.exception;

/** Ya existe un recurso con un dato que debe ser único (por ejemplo, el DNI). Se responde con HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
