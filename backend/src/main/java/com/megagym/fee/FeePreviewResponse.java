package com.megagym.fee;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Cómo quedaría el socio si se registra el pago. Es solo un cálculo: no guarda nada.
 *
 * @param periodStart cuándo arranca la primera cuota nueva
 * @param periodEnd   cuándo vence la última
 * @param total       precio por la cantidad de meses
 */
public record FeePreviewResponse(LocalDate periodStart, LocalDate periodEnd, BigDecimal total) {
}
