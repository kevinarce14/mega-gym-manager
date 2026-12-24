package com.megagym.fee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.Money;
import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.price.PriceService;

/**
 * Registro de cuotas y pagos (sección 5.3 de CLAUDE.md).
 *
 * Coordina las piezas: PriceService da el precio, BillingRules las fechas y Fee controla los saldos.
 */
@Service
@Transactional(readOnly = true)
public class FeeService {

    private final FeeRepository feeRepository;
    private final MemberRepository memberRepository;
    private final PriceService priceService;
    private final BillingRules billingRules;
    private final Clock clock;

    public FeeService(FeeRepository feeRepository, MemberRepository memberRepository,
            PriceService priceService, BillingRules billingRules, Clock clock) {
        this.feeRepository = feeRepository;
        this.memberRepository = memberRepository;
        this.priceService = priceService;
        this.billingRules = billingRules;
        this.clock = clock;
    }

    /** Historial de cuotas de un socio, de la más nueva a la más vieja, incluidas las anuladas. */
    public List<FeeResponse> history(Long memberId) {
        findActiveMember(memberId);
        return feeRepository.findByMemberIdOrderByPeriodStartDescIdDesc(memberId).stream()
                .map(FeeResponse::from)
                .toList();
    }

    /** Calcula las fechas y el total de una cuota nueva sin registrarla, para mostrarlos antes de confirmar. */
    public FeePreviewResponse preview(Long memberId, FeePreviewRequest request) {
        findActiveMember(memberId);
        LocalDate paidAt = resolvePaidAt(request.paidAt());
        int months = request.months() != null ? request.months() : 1;
        List<FeePeriod> periods = billingRules.nextPeriods(lastDueDateOf(memberId), paidAt, months);
        BigDecimal price = priceService.currentAmount(request.paymentMethod(), paidAt);
        return new FeePreviewResponse(periods.getFirst().start(), periods.getLast().end(),
                price.multiply(BigDecimal.valueOf(months)));
    }

    /**
     * Registra una cuota por cada mes, con su primer pago. Se guardan todas o ninguna:
     * si algo falla, @Transactional deshace lo que ya se había guardado.
     */
    @Transactional
    public List<FeeResponse> create(Long memberId, FeeRequest request) {
        Member member = findActiveMember(memberId);
        LocalDate paidAt = resolvePaidAt(request.paidAt());
        int months = request.months() != null ? request.months() : 1;
        List<FeePeriod> periods = billingRules.nextPeriods(lastDueDateOf(memberId), paidAt, months);

        // El precio es el que regía el día del pago, por si se carga con atraso después de un aumento.
        BigDecimal price = priceService.currentAmount(request.paymentMethod(), paidAt);
        BigDecimal total = price.multiply(BigDecimal.valueOf(months));
        BigDecimal remaining = request.amount() != null ? normalize(request.amount()) : total;
        checkAmount(remaining, price, total, months);

        // Reparte lo entregado en orden: completa cada cuota y, si falta plata, el saldo queda en la última.
        List<Fee> fees = new ArrayList<>();
        for (FeePeriod period : periods) {
            Fee fee = new Fee(member, period, price, request.paymentMethod());
            BigDecimal applied = remaining.min(price);
            fee.addPayment(applied, request.paymentMethod(), paidAt);
            remaining = remaining.subtract(applied);
            fees.add(fee);
        }
        return feeRepository.saveAll(fees).stream().map(FeeResponse::from).toList();
    }

    /** Paga el saldo, o una parte, de una cuota parcial. */
    @Transactional
    public FeeResponse addPayment(Long feeId, PaymentRequest request) {
        LocalDate paidAt = resolvePaidAt(request.paidAt());
        Fee fee = feeRepository.findByIdForUpdate(feeId)
                .orElseThrow(() -> new ResourceNotFoundException("No existe una cuota con id " + feeId + "."));
        if (fee.getStatus() == FeeStatus.PAID) {
            throw new BusinessRuleException("La cuota ya está pagada por completo.");
        }
        fee.addPayment(normalize(request.amount()), request.paymentMethod(), paidAt);
        feeRepository.flush(); // inserta el pago ahora, para devolverlo con su id
        return FeeResponse.from(fee);
    }

    /** Anula un pago cargado por error y devuelve la cuota actualizada. */
    @Transactional
    public FeeResponse voidPayment(Long paymentId, VoidPaymentRequest request) {
        Fee fee = feeRepository.findByPaymentIdForUpdate(paymentId)
                .orElseThrow(() -> paymentNotFound(paymentId));
        Payment payment = fee.getPayments().stream()
                .filter(candidate -> paymentId.equals(candidate.getId()))
                .findFirst()
                .orElseThrow(() -> paymentNotFound(paymentId));

        payment.voidWith(request.reason());

        // Anular una cuota del medio dejaría un mes sin pagar tapado por las cuotas siguientes.
        // La excepción deshace la transacción, así que el pago no queda anulado.
        if (fee.getStatus() == FeeStatus.VOIDED && hasLaterFee(fee)) {
            throw new BusinessRuleException(
                    "El socio tiene cuotas posteriores. Anulá primero los pagos de la más nueva.");
        }
        return FeeResponse.from(fee);
    }

    // ----------------------------------------------------------------- auxiliares

    private Member findActiveMember(Long memberId) {
        return memberRepository.findByIdAndActiveTrue(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un socio activo con id " + memberId + "."));
    }

    /** Vencimiento de la última cuota no anulada; null si no tiene. */
    private LocalDate lastDueDateOf(Long memberId) {
        return feeRepository.findFirstByMemberIdAndStatusNotOrderByPeriodEndDesc(memberId, FeeStatus.VOIDED)
                .map(Fee::getPeriodEnd)
                .orElse(null);
    }

    private boolean hasLaterFee(Fee fee) {
        LocalDate lastDueDate = lastDueDateOf(fee.getMember().getId());
        return lastDueDate != null && lastDueDate.isAfter(fee.getPeriodEnd());
    }

    private LocalDate resolvePaidAt(LocalDate requested) {
        LocalDate today = LocalDate.now(clock);
        if (requested == null) {
            return today;
        }
        if (requested.isAfter(today)) {
            throw new BusinessRuleException("La fecha del pago no puede ser futura.");
        }
        return requested;
    }

    /** Lo entregado no puede superar el total ni dejar algún mes sin nada pagado. */
    private static void checkAmount(BigDecimal amount, BigDecimal price, BigDecimal total, int months) {
        if (amount.compareTo(total) > 0) {
            throw new BusinessRuleException("El monto supera el total a pagar (" + Money.format(total)
                    + "). Si paga por adelantado, aumentá la cantidad de meses.");
        }
        BigDecimal previousMonths = price.multiply(BigDecimal.valueOf(months - 1L));
        if (months > 1 && amount.compareTo(previousMonths) <= 0) {
            throw new BusinessRuleException("Para registrar " + months + " meses tiene que entregar más de "
                    + Money.format(previousMonths) + ". Registrá menos meses.");
        }
    }

    private static BigDecimal normalize(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    private static ResourceNotFoundException paymentNotFound(Long paymentId) {
        return new ResourceNotFoundException("No existe un pago con id " + paymentId + ".");
    }
}
