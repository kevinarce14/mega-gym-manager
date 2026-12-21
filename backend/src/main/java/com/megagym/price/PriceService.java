package com.megagym.price;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;

/**
 * Precios de la cuota por medio de pago, con historial (sección 5.2 de CLAUDE.md).
 *
 * El FeeService (paso 4) va a usar currentAmount() para sugerir el monto de una cuota nueva.
 */
@Service
@Transactional(readOnly = true)
public class PriceService {

    private final PriceRepository repository;
    private final Clock clock;

    public PriceService(PriceRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Precio vigente hoy de cada medio de pago, en el orden del enum (efectivo, transferencia, Mercado Pago). */
    public List<PriceResponse> currentPrices() {
        LocalDate today = LocalDate.now(clock);
        return Arrays.stream(PaymentMethod.values())
                .map(method -> PriceResponse.from(findCurrent(method, today)))
                .toList();
    }

    /** Monto vigente en una fecha para un medio de pago. */
    public BigDecimal currentAmount(PaymentMethod method, LocalDate date) {
        return findCurrent(method, date).getAmount();
    }

    /** Todos los precios cargados, incluidos los que todavía no rigen, del más nuevo al más viejo. */
    public List<PriceResponse> history() {
        return repository.findAllByOrderByValidFromDescIdDesc().stream()
                .map(PriceResponse::from)
                .toList();
    }

    @Transactional
    public PriceResponse create(PriceRequest request) {
        LocalDate today = LocalDate.now(clock);
        LocalDate validFrom = request.validFrom() != null ? request.validFrom() : today;
        if (validFrom.isBefore(today)) {
            throw new BusinessRuleException("El precio nuevo no puede regir desde una fecha pasada.");
        }
        // setScale(2): 55000 y 55000.00 quedan iguales. @Digits ya garantiza que no haya más de 2 decimales,
        // así que el redondeo nunca cambia el valor (UNNECESSARY falla si tuviera que redondear).
        BigDecimal amount = request.amount().setScale(2, RoundingMode.UNNECESSARY);

        Price saved = repository.save(new Price(request.paymentMethod(), amount, validFrom));
        return PriceResponse.from(saved);
    }

    // ----------------------------------------------------------------- auxiliares

    private Price findCurrent(PaymentMethod method, LocalDate date) {
        return repository.findFirstByPaymentMethodAndValidFromLessThanEqualOrderByValidFromDescIdDesc(method, date)
                .orElseThrow(() -> new BusinessRuleException(
                        "No hay un precio cargado para " + method.label() + ". Cargalo en Configuración."));
    }
}
