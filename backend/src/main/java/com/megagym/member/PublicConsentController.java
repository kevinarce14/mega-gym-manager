package com.megagym.member;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Lo que usa el socio desde su teléfono, SIN login (ver SecurityConfig). El código del enlace es la llave. */
@RestController
@RequestMapping("/api/public/consents/{token}")
@Tag(name = "Consentimiento de fotos")
@SecurityRequirements // en Swagger, sin candado
public class PublicConsentController {

    private final ConsentLinkService linkService;

    public PublicConsentController(ConsentLinkService linkService) {
        this.linkService = linkService;
    }

    @GetMapping
    @Operation(summary = "Abrir el enlace del QR", description = "Aviso de privacidad y nombre de pila del socio.")
    @ApiResponse(responseCode = "200", description = "El aviso")
    @ApiResponse(responseCode = "404", description = "El código no existe, venció o ya se usó")
    public ConsentPage open(@PathVariable String token) {
        return linkService.open(token);
    }

    @PostMapping
    @Operation(summary = "Responder", description = "Para aceptar hay que confirmar el DNI. Al quinto DNI "
            + "equivocado el código deja de servir.")
    @ApiResponse(responseCode = "204", description = "Respuesta guardada; el código ya no sirve")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o DNI equivocado")
    @ApiResponse(responseCode = "404", description = "El código no existe, venció o ya se usó")
    public ResponseEntity<Void> answer(@PathVariable String token, @Valid @RequestBody ConsentAnswer answer) {
        linkService.answer(token, answer);
        return ResponseEntity.noContent().build();
    }
}
