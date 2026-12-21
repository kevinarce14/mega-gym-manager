package com.megagym.fee;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface FeeRepository extends JpaRepository<Fee, Long> {

    /**
     * Historial de cuotas de un socio, de la más nueva a la más vieja.
     * @EntityGraph trae también los pagos en la misma consulta (JOIN), para no hacer una consulta por cuota.
     */
    @EntityGraph(attributePaths = "payments")
    List<Fee> findByMemberIdOrderByPeriodStartDescIdDesc(Long memberId);

    /** Cuota con el vencimiento más lejano, sin contar las del estado indicado (se usa con VOIDED). */
    Optional<Fee> findFirstByMemberIdAndStatusNotOrderByPeriodEndDesc(Long memberId, FeeStatus excluded);

    /**
     * Último vencimiento de cada socio, sin contar cuotas anuladas. Los que nunca pagaron no aparecen.
     * "select new" arma un record por fila en lugar de traer las cuotas enteras.
     */
    @Query("""
            select new com.megagym.fee.LastDueDate(f.member.id, max(f.periodEnd))
            from Fee f
            where f.member.id in :memberIds and f.status <> com.megagym.fee.FeeStatus.VOIDED
            group by f.member.id
            """)
    List<LastDueDate> findLastDueDates(Collection<Long> memberIds);

    /** Cuotas en un estado, con sus pagos (para calcular saldos). */
    @EntityGraph(attributePaths = "payments")
    List<Fee> findByStatusAndMemberIdIn(FeeStatus status, Collection<Long> memberIds);

    /**
     * Trae la cuota y la bloquea (SELECT ... FOR UPDATE) hasta que termine la transacción.
     * Si llegan dos pagos a la vez, el segundo espera al primero y ve el saldo ya actualizado.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Fee f where f.id = :id")
    Optional<Fee> findByIdForUpdate(Long id);

    /** Igual que la anterior, pero busca la cuota a la que pertenece un pago. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Fee f where f.id = (select p.fee.id from Payment p where p.id = :paymentId)")
    Optional<Fee> findByPaymentIdForUpdate(Long paymentId);
}
