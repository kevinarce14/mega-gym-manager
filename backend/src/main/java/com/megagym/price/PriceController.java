package com.megagym.price;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/prices")
@Tag(name = "Precios", description = "Precio de la cuota mensual según el medio de pago, con historial")
public class PriceController {

    private final PriceService priceService;

    public PriceController(PriceService priceService) {
        this.priceService = priceService;
    }

    @GetMapping
    @Operation(summary = "Precios vigentes",
            description = "Devuelve el precio que rige hoy para cada medio de pago.")
    @ApiResponse(responseCode = "200", description = "Un precio por medio de pago")
    public List<PriceResponse> current() {
        return priceService.currentPrices();
    }

    @GetMapping("/history")
    @Operation(summary = "Historial de precios",
            description = "Todos los precios cargados, del más nuevo al más viejo. Incluye los que todavía no rigen.")
    @ApiResponse(responseCode = "200", description = "Historial de precios")
    public List<PriceResponse> history() {
        return priceService.history();
    }

    @PostMapping
    @Operation(summary = "Cargar un precio nuevo",
            description = "No modifica los precios anteriores: agrega uno nuevo al historial. Si no se indica "
                    + "validFrom, rige desde hoy. Las cuotas ya registradas conservan su monto.")
    @ApiResponse(responseCode = "201", description = "Precio cargado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos o fecha pasada")
    public ResponseEntity<PriceResponse> create(@Valid @RequestBody PriceRequest request) {
        PriceResponse created = priceService.create(request);
        // No hay GET /api/prices/{id}: la Location apunta al historial, donde aparece el precio nuevo.
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/history").build().toUri();
        return ResponseEntity.created(location).body(created);
    }
}
