package com.megagym.daypass;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DayPassPriceRepository extends JpaRepository<DayPassPrice, Long> {

    /** Precio vigente en una fecha. Si hay dos del mismo día, vale el último cargado. */
    Optional<DayPassPrice> findFirstByValidFromLessThanEqualOrderByValidFromDescIdDesc(LocalDate date);

    /** Historial completo, del más nuevo al más viejo. */
    List<DayPassPrice> findAllByOrderByValidFromDescIdDesc();
}
