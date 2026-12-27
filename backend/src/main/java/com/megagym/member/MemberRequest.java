package com.megagym.member;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Datos que llegan para crear o editar un socio.
 * Las anotaciones de validación se verifican con @Valid en el controller (paso 3).
 * Formatos (teléfono, DNI) se normalizan en el service.
 */
public record MemberRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 80, message = "El nombre no puede superar los 80 caracteres")
        String firstName,

        @NotBlank(message = "El apellido es obligatorio")
        @Size(max = 80, message = "El apellido no puede superar los 80 caracteres")
        String lastName,

        @NotBlank(message = "El teléfono es obligatorio")
        @Size(max = 30, message = "El teléfono es demasiado largo")
        String phone,

        // Obligatorio solo al registrar: los socios cargados antes sin DNI se pueden editar igual.
        @NotBlank(groups = OnCreate.class, message = "El DNI es obligatorio")
        @Size(max = 12, message = "El DNI es demasiado largo")
        String dni,

        // Opcionales
        @Past(message = "La fecha de nacimiento tiene que ser anterior a hoy")
        LocalDate birthDate,

        @Email(message = "El email no tiene un formato válido")
        @Size(max = 120, message = "El email no puede superar los 120 caracteres")
        String email,

        @Size(max = 1000, message = "Las notas no pueden superar los 1000 caracteres")
        String notes,

        // Boolean (objeto) y no boolean: es opcional. Si no viene, se toma como "no aceptó".
        Boolean photoConsent,

        // Si no se envía, se usa la fecha de hoy
        @PastOrPresent(message = "La fecha de alta no puede ser futura")
        LocalDate joinedAt) {

    /**
     * Grupo de validación: las reglas con groups = OnCreate.class se revisan solo si el controller
     * pide ese grupo. Las que no indican grupo pertenecen a Default.
     */
    public interface OnCreate {
    }
}
