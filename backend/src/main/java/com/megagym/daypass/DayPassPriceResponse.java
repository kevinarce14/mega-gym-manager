package com.megagym.daypass;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Un precio por día tal como lo devuelve la API. */
public record DayPassPriceResponse(Long id, BigDecimal amount, LocalDate validFrom) {

    static DayPassPriceResponse from(DayPassPrice price) {
        return new DayPassPriceResponse(price.getId(), price.getAmount(), price.getValidFrom());
    }
}
