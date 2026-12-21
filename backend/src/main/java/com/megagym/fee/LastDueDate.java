package com.megagym.fee;

import java.time.LocalDate;

/** Resultado de FeeRepository.findLastDueDates: el último vencimiento de cada socio. */
public record LastDueDate(Long memberId, LocalDate dueDate) {
}
