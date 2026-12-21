package com.megagym.fee;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;

import com.megagym.common.Money;
import com.megagym.common.exception.BusinessRuleException;
import com.megagym.member.Member;
import com.megagym.price.PaymentMethod;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Cuota: un mes de un socio, con uno o varios pagos.
 *
 * No tiene setters. Los pagos se agregan con addPayment() y se anulan con Payment.voidWith(),
 * y ambos recalculan el estado. Así el estado nunca queda desactualizado respecto de los pagos.
 */
@Entity
@Table(name = "fees")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Fee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY: el socio no se trae de la base hasta que se usa. En @ManyToOne hay que pedirlo (por defecto es EAGER).
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false, updatable = false)
    private Member member;

    @Column(nullable = false)
    private LocalDate periodStart;

    @Column(nullable = false)
    private LocalDate periodEnd;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amountDue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private FeeStatus status = FeeStatus.PARTIAL; // hasta que se agregan los pagos

    // mappedBy: la clave foránea está del otro lado, en Payment.fee.
    // cascade PERSIST: al guardar la cuota se guardan sus pagos nuevos. No incluye REMOVE: los pagos no se borran.
    @OneToMany(mappedBy = "fee", cascade = CascadeType.PERSIST)
    @OrderBy("paidAt, id")
    private List<Payment> payments = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Fee(Member member, FeePeriod period, BigDecimal amountDue, PaymentMethod paymentMethod) {
        this.member = member;
        this.periodStart = period.start();
        this.periodEnd = period.end();
        this.amountDue = amountDue;
        this.paymentMethod = paymentMethod;
    }

    /** Lista de solo lectura: los pagos se agregan únicamente con addPayment(). */
    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    /** Aplica un pago a la cuota. No puede superar el saldo pendiente. */
    public Payment addPayment(BigDecimal amount, PaymentMethod method, LocalDate paidAt) {
        if (status == FeeStatus.VOIDED) {
            throw new BusinessRuleException("La cuota está anulada. Registrá una cuota nueva.");
        }
        if (amount.signum() <= 0) {
            throw new BusinessRuleException("El monto del pago tiene que ser mayor a cero.");
        }
        if (amount.compareTo(balance()) > 0) {
            throw new BusinessRuleException(
                    "El pago supera el saldo pendiente de la cuota (" + Money.format(balance()) + ").");
        }
        Payment payment = new Payment(this, amount, method, paidAt);
        payments.add(payment);
        refreshStatus();
        return payment;
    }

    /** Total entregado, sin contar los pagos anulados. */
    public BigDecimal paidAmount() {
        return payments.stream()
                .filter(payment -> !payment.isVoided())
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Saldo pendiente. Una cuota anulada no genera deuda. */
    public BigDecimal balance() {
        return status == FeeStatus.VOIDED ? BigDecimal.ZERO : amountDue.subtract(paidAmount());
    }

    void refreshStatus() {
        BigDecimal paid = paidAmount();
        if (paid.signum() == 0) {
            status = FeeStatus.VOIDED;
        } else {
            status = paid.compareTo(amountDue) >= 0 ? FeeStatus.PAID : FeeStatus.PARTIAL;
        }
    }
}
