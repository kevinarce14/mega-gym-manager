package com.megagym.fee;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeRepository extends JpaRepository<Fee, Long> {

    /**
     * Historial de cuotas de un socio, de la más nueva a la más vieja.
     * @EntityGraph trae también los pagos en la misma consulta (JOIN), para no hacer una consulta por cuota.
     */
    @EntityGraph(attributePaths = "payments")
    List<Fee> findByMemberIdOrderByPeriodStartDescIdDesc(Long memberId);

    /** Cuota con el vencimiento más lejano, sin contar las del estado indicado (se usa con VOIDED). */
    Optional<Fee> findFirstByMemberIdAndStatusNotOrderByPeriodEndDesc(Long memberId, FeeStatus excluded);
}
