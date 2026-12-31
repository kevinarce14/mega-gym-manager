package com.megagym.daypass;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DayPassRepository extends JpaRepository<DayPass, Long> {

    /** Cobros sin anular de un período, en el orden en que se hicieron. */
    List<DayPass> findByVoidedFalseAndPaidAtBetweenOrderByPaidAtAscIdAsc(LocalDate from, LocalDate to);
}
