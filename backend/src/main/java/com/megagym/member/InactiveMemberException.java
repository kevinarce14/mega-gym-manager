package com.megagym.member;

import com.megagym.common.exception.DuplicateResourceException;

import lombok.Getter;

/**
 * El DNI es de un socio dado de baja. Es un caso particular de dato duplicado (también responde 409),
 * pero lleva el id del socio para que el frontend pueda ofrecer reactivarlo.
 */
@Getter
public class InactiveMemberException extends DuplicateResourceException {

    private final Long memberId;

    public InactiveMemberException(Member member) {
        super("%s %s ya fue socio con el DNI %s y está dado de baja."
                .formatted(member.getFirstName(), member.getLastName(), member.getDni()));
        this.memberId = member.getId();
    }
}
