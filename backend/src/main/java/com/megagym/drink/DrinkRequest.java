package com.megagym.drink;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Datos para agregar o cambiar una bebida de la lista. */
public record DrinkRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 60, message = "El nombre no puede superar los 60 caracteres")
        String name,

        @NotNull(message = "El precio es obligatorio")
        @Positive(message = "El precio tiene que ser mayor a cero")
        @Digits(integer = 7, fraction = 2, message = "El precio puede tener hasta 7 cifras y 2 decimales")
        BigDecimal price) {
}
