package com.megagym.member;

import io.swagger.v3.oas.annotations.media.Schema;

public record ConsentLinkRequest(
        @Schema(description = "true = es menor de edad, acepta un adulto. Si la fecha de nacimiento ya lo dice, no hace falta")
        boolean minor) {
}
