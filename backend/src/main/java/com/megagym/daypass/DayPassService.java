package com.megagym.daypass;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;

/** Pagos por día y su precio (sección 5.7 de CLAUDE.md). No afectan a los socios: solo suman a la caja. */
@Service
@Transactional(readOnly = true)
public class DayPassService {

    private final DayPassRepository repository;
    private final DayPassPriceRepository priceRepository;
    private final Clock clock;

    public DayPassService(DayPassRepository repository, DayPassPriceRepository priceRepository, Clock clock) {
        this.repository = repository;
        this.priceRepository = priceRepository;
        this.clock = clock;
    }

    @Transactional
    public DayPassResponse create(DayPassRequest request) {
        LocalDate today = LocalDate.now(clock);
        LocalDate paidAt = request.paidAt() != null ? request.paidAt() : today;
        if (paidAt.isAfter(today)) {
            throw new BusinessRuleException("La fecha del pago no puede ser futura.");
        }
        BigDecimal amount = request.amount() != null
                ? normalize(request.amount())
                : findPrice(paidAt).getAmount();
        return DayPassResponse.from(repository.save(new DayPass(request.paymentMethod(), amount, paidAt)));
    }

    /** Anula un pago por día cargado por error. */
    @Transactional
    public DayPassResponse voidDayPass(Long id, String reason) {
        DayPass dayPass = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un pago por día con id " + id + "."));
        dayPass.voidWith(reason);
        return DayPassResponse.from(dayPass);
    }

    /** El precio que rige hoy. */
    public DayPassPriceResponse currentPrice() {
        return DayPassPriceResponse.from(findPrice(LocalDate.now(clock)));
    }

    /** Todos los precios, incluidos los que todavía no rigen, del más nuevo al más viejo. */
    public List<DayPassPriceResponse> priceHistory() {
        return priceRepository.findAllByOrderByValidFromDescIdDesc().stream()
                .map(DayPassPriceResponse::from)
                .toList();
    }

    @Transactional
    public DayPassPriceResponse createPrice(DayPassPriceRequest request) {
        LocalDate today = LocalDate.now(clock);
        LocalDate validFrom = request.validFrom() != null ? request.validFrom() : today;
        if (validFrom.isBefore(today)) {
            throw new BusinessRuleException("El precio nuevo no puede regir desde una fecha pasada.");
        }
        return DayPassPriceResponse.from(
                priceRepository.save(new DayPassPrice(normalize(request.amount()), validFrom)));
    }

    private DayPassPrice findPrice(LocalDate date) {
        return priceRepository.findFirstByValidFromLessThanEqualOrderByValidFromDescIdDesc(date)
                .orElseThrow(() -> new BusinessRuleException(
                        "No hay un precio por día cargado. Cargalo en Configuración."));
    }

    /** @Digits ya garantiza que no haya más de 2 decimales: nunca redondea. */
    private static BigDecimal normalize(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }
}
