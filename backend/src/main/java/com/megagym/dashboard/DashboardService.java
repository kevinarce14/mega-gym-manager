package com.megagym.dashboard;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.dashboard.DashboardResponse.MemberCounts;
import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberBillingService;
import com.megagym.fee.MemberStatus;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.reminder.ReminderService;

/** Reúne los datos del panel de inicio. No tiene reglas propias: usa las de cuotas y recordatorios. */
@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final MemberRepository memberRepository;
    private final MemberBillingService billingService;
    private final ReminderService reminderService;

    public DashboardService(MemberRepository memberRepository, MemberBillingService billingService,
            ReminderService reminderService) {
        this.memberRepository = memberRepository;
        this.billingService = billingService;
        this.reminderService = reminderService;
    }

    public DashboardResponse get() {
        return new DashboardResponse(countMembers(), reminderService.today());
    }

    /** Para los empleados: los recordatorios salen del WhatsApp del dueño, así que solo los ve él. */
    public DashboardResponse getWithoutReminders() {
        return new DashboardResponse(countMembers(), List.of());
    }

    private MemberCounts countMembers() {
        List<Member> members = memberRepository.findByActiveTrue();
        Collection<MemberBilling> billings = billingService.of(members).values();

        // groupingBy + counting: el GROUP BY ... COUNT(*) de SQL, pero en memoria,
        // porque el estado se calcula en Java y no está en la base.
        Map<MemberStatus, Long> byStatus = billings.stream()
                .map(MemberBilling::status)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return new MemberCounts(
                byStatus.getOrDefault(MemberStatus.UP_TO_DATE, 0L),
                byStatus.getOrDefault(MemberStatus.DUE_SOON, 0L),
                byStatus.getOrDefault(MemberStatus.OVERDUE, 0L),
                byStatus.getOrDefault(MemberStatus.INACTIVE, 0L),
                billings.stream().filter(MemberBilling::hasDebt).count(),
                members.stream().filter(Member::isIncomplete).count());
    }
}
