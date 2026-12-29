package com.megagym.member;

import com.megagym.common.exception.BusinessRuleException;

/** Quien abrió el enlace escribió un DNI que no es el del socio. Se responde 400, como las demás reglas. */
public class WrongDniException extends BusinessRuleException {

    public WrongDniException() {
        super("Ese DNI no coincide con el que se registró. Revisalo o avisá en el mostrador.");
    }
}
