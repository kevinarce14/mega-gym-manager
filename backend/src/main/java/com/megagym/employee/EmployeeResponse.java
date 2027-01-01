package com.megagym.employee;

import com.megagym.user.AppUser;

import io.swagger.v3.oas.annotations.media.Schema;

public record EmployeeResponse(
        Long id,
        String name,
        @Schema(description = "Su cuenta de Google")
        String email,
        @Schema(description = "true = usó la invitación y falta aprobarlo; todavía no puede entrar")
        boolean pending) {

    static EmployeeResponse from(AppUser user) {
        return new EmployeeResponse(user.getId(), user.getName(), user.getEmail(), user.isPending());
    }
}
