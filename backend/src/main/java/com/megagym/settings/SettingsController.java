package com.megagym.settings;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/settings")
@Tag(name = "Configuración", description = "Nombre del gimnasio, umbrales y mensajes de WhatsApp")
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    @Operation(summary = "Ver la configuración")
    @ApiResponse(responseCode = "200", description = "Configuración vigente")
    public SettingsData get() {
        return settingsService.get();
    }

    @PutMapping
    @Operation(summary = "Guardar la configuración",
            description = "Reemplaza todos los valores y rige al instante. En los mensajes se pueden usar "
                    + "{nombre}, {fecha}, {gimnasio} y {saldo}.")
    @ApiResponse(responseCode = "200", description = "Configuración guardada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o variable desconocida en un mensaje")
    public SettingsData update(@Valid @RequestBody SettingsData data) {
        return settingsService.update(data);
    }
}
