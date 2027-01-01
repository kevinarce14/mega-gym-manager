package com.megagym.drink;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.price.PaymentMethod;
import com.megagym.user.Authored;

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

/** Venta de una bebida (una o varias unidades). Copia el nombre y el monto: no cambia si después cambia la lista. */
@Entity
@Table(name = "drink_sales")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DrinkSale extends Authored {

    /** Nombre de las ventas que no son de la lista. */
    public static final String OTHER = "Otra";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate soldAt;

    @Column(nullable = false, length = 60)
    private String drinkName;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Column(nullable = false)
    private boolean voided;

    @Column(length = 255)
    private String voidReason;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public DrinkSale(String drinkName, int quantity, BigDecimal amount, PaymentMethod paymentMethod, LocalDate soldAt) {
        this.drinkName = drinkName;
        this.quantity = quantity;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.soldAt = soldAt;
    }

    /** Anula una venta cargada por error. Queda guardada con su motivo, pero deja de contar en la caja. */
    public void voidWith(String reason) {
        if (voided) {
            throw new BusinessRuleException("La venta ya estaba anulada.");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Indicá el motivo de la anulación.");
        }
        this.voided = true;
        this.voidReason = reason.trim();
    }
}
