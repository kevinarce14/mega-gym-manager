package com.megagym.drink;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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
@RequestMapping("/api")
@Tag(name = "Bebidas", description = "Lista de bebidas con su precio, y sus ventas")
public class DrinkController {

    private final DrinkService service;

    public DrinkController(DrinkService service) {
        this.service = service;
    }

    @GetMapping("/drinks")
    @Operation(summary = "Lista de bebidas")
    @ApiResponse(responseCode = "200", description = "Bebidas, en el orden en que se cargaron")
    public List<DrinkResponse> list() {
        return service.list();
    }

    @PostMapping("/drinks")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agregar una bebida a la lista")
    @ApiResponse(responseCode = "201", description = "Bebida agregada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "409", description = "Ya hay una bebida con ese nombre")
    public DrinkResponse create(@Valid @RequestBody DrinkRequest request) {
        return service.create(request);
    }

    @PutMapping("/drinks/{id}")
    @Operation(summary = "Cambiar el nombre o el precio de una bebida", description = "Lo ya vendido no cambia.")
    @ApiResponse(responseCode = "200", description = "Bebida actualizada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos")
    @ApiResponse(responseCode = "404", description = "La bebida no existe")
    @ApiResponse(responseCode = "409", description = "Ya hay una bebida con ese nombre")
    public DrinkResponse update(@PathVariable Long id, @Valid @RequestBody DrinkRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/drinks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Quitar una bebida de la lista", description = "Lo ya vendido sigue en la caja.")
    @ApiResponse(responseCode = "204", description = "Bebida quitada")
    @ApiResponse(responseCode = "404", description = "La bebida no existe")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/drink-sales")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar una venta",
            description = "Con drinkId, cobra el precio de la lista por la cantidad. Sin drinkId es \"Otra\" y usa amount.")
    @ApiResponse(responseCode = "201", description = "Venta registrada")
    @ApiResponse(responseCode = "400", description = "Datos inválidos, fecha futura, o faltan o sobran drinkId y amount")
    @ApiResponse(responseCode = "404", description = "La bebida no existe")
    public DrinkSaleResponse sell(@Valid @RequestBody DrinkSaleRequest request) {
        return service.sell(request);
    }

    @PostMapping("/drink-sales/{id}/void")
    @Operation(summary = "Anular una venta cargada por error",
            description = "No se borra: queda guardada con su motivo y deja de contar en la caja.")
    @ApiResponse(responseCode = "200", description = "Venta anulada")
    @ApiResponse(responseCode = "400", description = "Falta el motivo o ya estaba anulada")
    @ApiResponse(responseCode = "404", description = "La venta no existe")
    public DrinkSaleResponse voidSale(@PathVariable Long id, @Valid @RequestBody VoidPaymentRequest request) {
        return service.voidSale(id, request.reason());
    }
}
