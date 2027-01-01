package com.megagym.fee;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/**
 * Consultas sobre pagos. Extiende Repository y no JpaRepository a propósito: así no hereda save() ni
 * delete(), porque los pagos solo se crean y anulan a través de su cuota (Fee).
 */
public interface PaymentRepository extends Repository<Payment, Long> {

    /** Total cobrado con cada medio de pago, sin los anulados. Los medios sin pagos no aparecen. */
    @Query("""
            select new com.megagym.fee.PaymentMethodTotal(p.paymentMethod, sum(p.amount), count(p))
            from Payment p
            where p.paidAt between :from and :to and p.voided = false
            group by p.paymentMethod
            """)
    List<PaymentMethodTotal> totalsByMethod(LocalDate from, LocalDate to);

    /**
     * Pagos sin anular, en el orden en que se hicieron. "join fetch" trae la cuota, el socio y quién lo cobró en la misma
     * consulta: como son LAZY, si no, se haría una consulta más por cada pago (el problema "N+1").
     */
    @Query("""
            select p
            from Payment p join fetch p.fee f join fetch f.member left join fetch p.createdBy
            where p.paidAt between :from and :to and p.voided = false
            order by p.paidAt, p.id
            """)
    List<Payment> findValidBetween(LocalDate from, LocalDate to);
}
