package com.megagym.drink;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DrinkSaleRepository extends JpaRepository<DrinkSale, Long> {

    /** Ventas sin anular de un período, primero las más nuevas: son las que se suelen querer corregir. */
    List<DrinkSale> findByVoidedFalseAndSoldAtBetweenOrderBySoldAtDescIdDesc(LocalDate from, LocalDate to);
}
