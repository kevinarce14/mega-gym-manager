package com.megagym.daypass;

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

/** Pago por día: solo el cobro, sin ningún dato de la persona. */
@Entity
@Table(name = "day_passes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DayPass extends Authored {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate paidAt;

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

    public DayPass(PaymentMethod paymentMethod, BigDecimal amount, LocalDate paidAt) {
        this.paymentMethod = paymentMethod;
        this.amount = amount;
        this.paidAt = paidAt;
    }

    /** Anula un cobro cargado por error. Queda guardado con su motivo, pero deja de contar en la caja. */
    public void voidWith(String reason) {
        if (voided) {
            throw new BusinessRuleException("El pago ya estaba anulado.");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Indicá el motivo de la anulación.");
        }
        this.voided = true;
        this.voidReason = reason.trim();
    }
}
