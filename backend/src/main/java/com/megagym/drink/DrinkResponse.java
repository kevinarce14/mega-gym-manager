package com.megagym.drink;

import java.math.BigDecimal;

/** Una bebida de la lista tal como la devuelve la API. */
public record DrinkResponse(Long id, String name, BigDecimal price) {

    static DrinkResponse from(Drink drink) {
        return new DrinkResponse(drink.getId(), drink.getName(), drink.getPrice());
    }
}
