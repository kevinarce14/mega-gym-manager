package com.megagym.fee;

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
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Pago: dinero que entrega el socio para una cuota. Se crea con Fee.addPayment(). */
@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment extends Authored {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Lado "dueño" de la relación: esta tabla tiene la columna fee_id.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_id", nullable = false, updatable = false)
    private Fee fee;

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

    // Sin "public": solo Fee puede crear pagos.
    Payment(Fee fee, BigDecimal amount, PaymentMethod paymentMethod, LocalDate paidAt) {
        this.fee = fee;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.paidAt = paidAt;
    }

    /** Anula un pago cargado por error. Queda en el historial y se recalcula el estado de la cuota. */
    public void voidWith(String reason) {
        if (voided) {
            throw new BusinessRuleException("El pago ya estaba anulado.");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleException("Indicá el motivo de la anulación.");
        }
        this.voided = true;
        this.voidReason = reason.trim();
        fee.refreshStatus();
    }
}
