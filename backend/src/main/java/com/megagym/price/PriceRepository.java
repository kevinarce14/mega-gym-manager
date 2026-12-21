package com.megagym.price;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PriceRepository extends JpaRepository<Price, Long> {

    /**
     * Precio vigente de un medio de pago en una fecha.
     *
     * Query derivation con un nombre largo, que se lee así:
     * findFirst                      -> LIMIT 1
     * ByPaymentMethod                -> WHERE payment_method = ?
     * AndValidFromLessThanEqual      ->   AND valid_from <= ?
     * OrderByValidFromDescIdDesc     -> ORDER BY valid_from DESC, id DESC
     */
    Optional<Price> findFirstByPaymentMethodAndValidFromLessThanEqualOrderByValidFromDescIdDesc(
            PaymentMethod paymentMethod, LocalDate date);

    /** Historial completo, del más nuevo al más viejo. */
    List<Price> findAllByOrderByValidFromDescIdDesc();
}
