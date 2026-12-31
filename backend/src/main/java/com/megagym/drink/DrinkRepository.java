package com.megagym.drink;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DrinkRepository extends JpaRepository<Drink, Long> {

    /** En el orden en que se cargaron: los botones no cambian de lugar. */
    List<Drink> findAllByOrderById();

    Optional<Drink> findByNameIgnoreCase(String name);
}
