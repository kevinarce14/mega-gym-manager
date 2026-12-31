package com.megagym.daypass;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Precio por día desde una fecha, igual para todos los medios de pago. No se edita: cada cambio es una fila nueva. */
@Entity
@Table(name = "day_pass_prices")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DayPassPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate validFrom;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public DayPassPrice(BigDecimal amount, LocalDate validFrom) {
        this.amount = amount;
        this.validFrom = validFrom;
    }
}
