package com.megagym.employee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InvitationRequest(

        @NotBlank(message = "Escribí el nombre del empleado")
        @Size(max = 80, message = "El nombre no puede tener más de 80 caracteres")
        String name) {
}
