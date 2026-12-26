package com.megagym.fee;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.settings.Settings;

/**
 * Reglas de fechas de las cuotas y estado del socio (secciones 5.3 y 5.4 de CLAUDE.md).
 *
 * Solo hace cálculos: no consulta la base ni el reloj. Todas las fechas, incluida la de hoy,
 * llegan por parámetro, así que el mismo dato de entrada da siempre el mismo resultado.
 */
@Component
public class BillingRules {

    private final BillingProperties properties;

    public BillingRules(BillingProperties properties) {
        this.properties = properties;
    }

    /**
     * Períodos de las cuotas que cubre un pago.
     *
     * @param lastDueDate vencimiento de la última cuota del socio; null si nunca pagó
     * @param paidAt      día del pago
     * @param months      cantidad de meses que paga juntos
     */
    public List<FeePeriod> nextPeriods(LocalDate lastDueDate, LocalDate paidAt, int months) {
        if (months < 1) {
            throw new BusinessRuleException("La cantidad de meses tiene que ser al menos 1.");
        }
        LocalDate start = nextStart(lastDueDate, paidAt);

        // Cada fecha se calcula desde el inicio, no desde la cuota anterior. Encadenando, un socio que
        // arranca el 31/01 pasaría al 28/02 y quedaría en el día 28 para siempre: 28/03, 28/04...
        return IntStream.range(0, months)
                .mapToObj(i -> new FeePeriod(start.plusMonths(i), start.plusMonths(i + 1L)))
                .toList();
    }

    /**
     * Estado del socio en una fecha.
     *
     * @param lastDueDate vencimiento de la última cuota; null si nunca pagó
     * @param joinedAt    fecha de alta: si nunca pagó, se cuenta desde acá
     * @param settings    umbrales de "por vencer" e "inactivo"
     */
    public MemberStatus statusOf(LocalDate lastDueDate, LocalDate joinedAt, LocalDate today, Settings settings) {
        if (lastDueDate != null && !today.isAfter(lastDueDate)) {
            boolean dueSoon = !today.plusDays(settings.getDueSoonDays()).isBefore(lastDueDate);
            return dueSoon ? MemberStatus.DUE_SOON : MemberStatus.UP_TO_DATE;
        }
        LocalDate withoutFeeSince = lastDueDate != null ? lastDueDate : joinedAt;
        boolean inactive = today.isAfter(withoutFeeSince.plusMonths(settings.getInactiveAfterMonths()));
        return inactive ? MemberStatus.INACTIVE : MemberStatus.OVERDUE;
    }

    private LocalDate nextStart(LocalDate lastDueDate, LocalDate paidAt) {
        if (lastDueDate == null) {
            return paidAt;
        }
        if (!paidAt.isAfter(lastDueDate)) {
            return lastDueDate; // paga antes de vencer: no pierde los días que le quedan
        }
        // Continuar desde el vencimiento anterior solo tiene sentido si la cuota nueva sigue vigente
        // después del pago. Si no, el socio pagaría una cuota que ya nace vencida.
        boolean continues = properties.lateFeeStart() == LateFeeStart.PREVIOUS_DUE_DATE
                && lastDueDate.plusMonths(1).isAfter(paidAt);
        return continues ? lastDueDate : paidAt;
    }
}
