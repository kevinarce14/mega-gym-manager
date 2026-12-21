package com.megagym.price;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Un precio de la cuota para un medio de pago, desde una fecha.
 *
 * Entidad INMUTABLE: solo tiene getters. Un precio no se edita; si cambia, se crea otro
 * (así queda el historial). Por eso no lleva @Setter.
 */
@Entity
@Table(name = "prices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Price {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // STRING: guarda "CASH". Sin esto JPA guardaría el número de orden (0, 1, 2): frágil.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    // precision = dígitos totales, scale = decimales -> NUMERIC(12, 2)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate validFrom;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Price(PaymentMethod paymentMethod, BigDecimal amount, LocalDate validFrom) {
        this.paymentMethod = paymentMethod;
        this.amount = amount;
        this.validFrom = validFrom;
    }
}
