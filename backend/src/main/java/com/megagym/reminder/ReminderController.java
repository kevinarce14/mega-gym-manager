package com.megagym.reminder;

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

@RestController
@RequestMapping("/api")
@Tag(name = "Recordatorios", description = "Avisos de vencimiento y saldo por WhatsApp")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @GetMapping("/reminders/today")
    @Operation(summary = "Recordatorios para hoy",
            description = "Socios a los que conviene avisar: cuota por vencer, que vence hoy o vencida hace pocos días. "
                    + "Los que se enviaron hoy vienen con sentToday en true.")
    @ApiResponse(responseCode = "200", description = "Recordatorios, primero los más atrasados")
    public List<ReminderResponse> today() {
        return reminderService.today();
    }

    @GetMapping("/members/{memberId}/reminders")
    @Operation(summary = "Recordatorios disponibles para un socio",
            description = "El que corresponde a su vencimiento y, si debe, el de saldo pendiente.")
    @ApiResponse(responseCode = "200", description = "Recordatorios (vacía si nunca pagó)")
    @ApiResponse(responseCode = "404", description = "El socio no existe o fue dado de baja")
    public List<ReminderResponse> availableFor(@PathVariable Long memberId) {
        return reminderService.availableFor(memberId);
    }

    @PostMapping("/reminders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar el envío de un recordatorio",
            description = "Lo deja registrado como enviado y devuelve el enlace de WhatsApp.")
    @ApiResponse(responseCode = "201", description = "Envío registrado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o el recordatorio ya no corresponde")
    @ApiResponse(responseCode = "404", description = "El socio no existe o fue dado de baja")
    public ReminderResponse send(@Valid @RequestBody ReminderRequest request) {
        return reminderService.send(request);
    }
}
