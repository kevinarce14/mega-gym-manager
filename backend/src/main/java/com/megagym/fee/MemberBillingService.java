package com.megagym.fee;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.member.Member;
import com.megagym.settings.Settings;
import com.megagym.settings.SettingsService;

/** Calcula estado, vencimiento y saldo de los socios (sección 5.4 de CLAUDE.md). */
@Service
@Transactional(readOnly = true)
public class MemberBillingService {

    private final FeeRepository feeRepository;
    private final BillingRules billingRules;
    private final SettingsService settingsService;
    private final Clock clock;

    public MemberBillingService(FeeRepository feeRepository, BillingRules billingRules,
            SettingsService settingsService, Clock clock) {
        this.feeRepository = feeRepository;
        this.billingRules = billingRules;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    public MemberBilling of(Member member) {
        return of(List.of(member)).get(member.getId());
    }

    /**
     * Situación de varios socios, por id. Hace tres consultas en total, sean 5 socios o 200:
     * consultar socio por socio sería el problema N+1.
     */
    public Map<Long, MemberBilling> of(Collection<Member> members) {
        if (members.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = members.stream().map(Member::getId).toList();

        Map<Long, LocalDate> dueDates = feeRepository.findLastDueDates(ids).stream()
                .collect(Collectors.toMap(LastDueDate::memberId, LastDueDate::dueDate));

        // Solo las cuotas parciales tienen saldo, y son pocas: se suma con Fee.balance(), sin repetir la regla en SQL.
        Map<Long, BigDecimal> balances = feeRepository.findByStatusAndMemberIdIn(FeeStatus.PARTIAL, ids).stream()
                .collect(Collectors.groupingBy(fee -> fee.getMember().getId(),
                        Collectors.reducing(BigDecimal.ZERO, Fee::balance, BigDecimal::add)));

        LocalDate today = LocalDate.now(clock);
        Settings settings = settingsService.current();
        return members.stream()
                .collect(Collectors.toMap(Member::getId, billingOf(dueDates, balances, today, settings)));
    }

    private Function<Member, MemberBilling> billingOf(
            Map<Long, LocalDate> dueDates, Map<Long, BigDecimal> balances, LocalDate today, Settings settings) {
        return member -> {
            LocalDate dueDate = dueDates.get(member.getId());
            MemberStatus status = billingRules.statusOf(dueDate, member.getJoinedAt(), today, settings);
            return new MemberBilling(status, status.label(), dueDate,
                    balances.getOrDefault(member.getId(), BigDecimal.ZERO));
        };
    }
}
