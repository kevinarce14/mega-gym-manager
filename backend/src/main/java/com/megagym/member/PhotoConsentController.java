package com.megagym.member;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Lo que cada socio decidió sobre su foto. No hay edición ni borrado: las decisiones se acumulan. */
@RestController
@RequestMapping("/api/members/{id}")
@Tag(name = "Consentimiento de fotos", description = "Permiso de cada socio para guardar su foto")
public class PhotoConsentController {

    private final PhotoConsentService consentService;
    private final ConsentLinkService linkService;

    public PhotoConsentController(PhotoConsentService consentService, ConsentLinkService linkService) {
        this.consentService = consentService;
        this.linkService = linkService;
    }

    @PostMapping("/photo-consents")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar la decisión de un socio",
            description = "accepted = true: firmó la hoja en papel. accepted = false: no quiso foto o retiró su "
                    + "permiso, y si tenía foto se borra. La última decisión es la que vale.")
    @ApiResponse(responseCode = "201", description = "Decisión registrada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, o falta el adulto responsable de un menor")
    @ApiResponse(responseCode = "404", description = "El socio no existe, o aceptó pero está dado de baja")
    public PhotoConsentResponse register(@PathVariable Long id, @Valid @RequestBody PhotoConsentRequest request) {
        return consentService.register(id, request);
    }

    @GetMapping("/photo-consents")
    @Operation(summary = "Historial de decisiones de un socio", description = "De la más nueva a la más vieja.")
    @ApiResponse(responseCode = "200", description = "Vacío si todavía no se le preguntó")
    @ApiResponse(responseCode = "404", description = "El socio no existe")
    public List<PhotoConsentResponse> history(@PathVariable Long id) {
        return consentService.history(id);
    }

    @PostMapping("/consent-links")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear el código del QR",
            description = "Para que el socio acepte desde su teléfono. Vence a los 15 minutos, sirve una sola vez "
                    + "y anula el anterior.")
    @ApiResponse(responseCode = "201", description = "Código creado")
    @ApiResponse(responseCode = "400", description = "Falta el DNI del socio o los datos del responsable")
    @ApiResponse(responseCode = "404", description = "El socio no existe o fue dado de baja")
    public ConsentLinkResponse createLink(@PathVariable Long id, @RequestBody ConsentLinkRequest request) {
        return linkService.create(id, request.minor());
    }
}
