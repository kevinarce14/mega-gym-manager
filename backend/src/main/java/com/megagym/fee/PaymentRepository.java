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
}
