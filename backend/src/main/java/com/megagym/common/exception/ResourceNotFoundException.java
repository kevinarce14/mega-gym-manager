package com.megagym.common.exception;

/** El recurso pedido no existe (o fue dado de baja). Se responde con HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
