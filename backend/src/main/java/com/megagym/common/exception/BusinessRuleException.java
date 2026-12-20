package com.megagym.common.exception;

/** Un dato no cumple una regla de negocio (por ejemplo, un teléfono que no se puede interpretar). Se responde con HTTP 400. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
