package com.megagym.daypass;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.megagym.fee.VoidPaymentRequest;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/day-passes")
@Tag(name = "Pagos por día", description = "Cobros de un solo día, sin socio ni datos de la persona")
public class DayPassController {

    private final DayPassService service;

    public DayPassController(DayPassService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un pago por día",
            description = "Si no se indica el monto, usa el precio por día vigente. Se ve en la caja del mes.")
    @ApiResponse(responseCode = "201", description = "Pago registrado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o fecha futura")
    public DayPassResponse create(@Valid @RequestBody DayPassRequest request) {
        return service.create(request);
    }

    @PostMapping("/{id}/void")
    @Operation(summary = "Anular un pago por día cargado por error",
            description = "No se borra: queda guardado con su motivo y deja de contar en la caja.")
    @ApiResponse(responseCode = "200", description = "Pago anulado")
    @ApiResponse(responseCode = "400", description = "Falta el motivo o ya estaba anulado")
    @ApiResponse(responseCode = "404", description = "El pago no existe")
    public DayPassResponse voidDayPass(@PathVariable Long id, @Valid @RequestBody VoidPaymentRequest request) {
        return service.voidDayPass(id, request.reason());
    }

    @GetMapping("/price")
    @Operation(summary = "Precio por día vigente", description = "Es el mismo para todos los medios de pago.")
    @ApiResponse(responseCode = "200", description = "Precio que rige hoy")
    @ApiResponse(responseCode = "400", description = "No hay un precio cargado")
    public DayPassPriceResponse currentPrice() {
        return service.currentPrice();
    }

    @GetMapping("/prices")
    @Operation(summary = "Historial del precio por día",
            description = "Del más nuevo al más viejo. Incluye los que todavía no rigen.")
    @ApiResponse(responseCode = "200", description = "Historial de precios")
    public List<DayPassPriceResponse> priceHistory() {
        return service.priceHistory();
    }

    @PostMapping("/prices")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cargar un precio por día nuevo",
            description = "Se agrega al historial. Si no se indica validFrom, rige desde hoy. Lo ya cobrado no cambia.")
    @ApiResponse(responseCode = "201", description = "Precio cargado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o fecha pasada")
    public DayPassPriceResponse createPrice(@Valid @RequestBody DayPassPriceRequest request) {
        return service.createPrice(request);
    }
}
