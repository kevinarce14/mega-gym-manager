package com.megagym.fee;

import java.time.LocalDate;

/**
 * Período de una cuota: desde el día en que arranca hasta el día en que vence.
 * El día del vencimiento la cuota todavía está vigente; recién al día siguiente está vencida.
 */
public record FeePeriod(LocalDate start, LocalDate end) {
}
