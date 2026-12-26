package com.megagym.reminder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberBillingService;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.member.MemberSummary;
import com.megagym.reminder.ReminderRules.Suggestion;
import com.megagym.settings.Settings;
import com.megagym.settings.SettingsService;

/** Recordatorios de vencimientos y saldos (sección 5.5 de CLAUDE.md). */
@Service
@Transactional(readOnly = true)
public class ReminderService {

    private final MemberRepository memberRepository;
    private final MemberBillingService billingService;
    private final ReminderLogRepository logRepository;
    private final ReminderRules rules;
    private final ReminderMessages messages;
    private final ReminderSender sender;
    private final SettingsService settingsService;
    private final Clock clock;

    public ReminderService(MemberRepository memberRepository, MemberBillingService billingService,
            ReminderLogRepository logRepository, ReminderRules rules, ReminderMessages messages,
            ReminderSender sender, SettingsService settingsService, Clock clock) {
        this.memberRepository = memberRepository;
        this.billingService = billingService;
        this.logRepository = logRepository;
        this.rules = rules;
        this.messages = messages;
        this.sender = sender;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    /**
     * Recordatorios para hoy, primero los más atrasados. Los enviados hoy siguen en la lista, marcados;
     * los que se enviaron un día anterior ya no aparecen.
     */
    public List<ReminderResponse> today() {
        LocalDate today = LocalDate.now(clock);
        List<Member> members = memberRepository.findByActiveTrue();
        Map<Long, MemberBilling> billings = billingService.of(members);

        Settings settings = settingsService.current();
        Map<Member, Suggestion> suggestions = new HashMap<>();
        for (Member member : members) {
            rules.suggestionFor(billings.get(member.getId()).dueDate(), today, settings)
                    .ifPresent(suggestion -> suggestions.put(member, suggestion));
        }
        if (suggestions.isEmpty()) {
            return List.of();
        }

        LocalDate earliest = suggestions.values().stream().map(Suggestion::since).min(Comparator.naturalOrder()).get();
        List<ReminderLog> logs = logsSince(suggestions.keySet().stream().map(Member::getId).toList(), earliest);

        List<ReminderResponse> result = new ArrayList<>();
        suggestions.forEach((member, suggestion) -> {
            LocalDate lastSent = lastSent(logs, member, suggestion.type());
            // Solo cuenta desde que se empezó a sugerir: un aviso de la cuota anterior no tapa el de esta.
            boolean alreadySent = lastSent != null && !lastSent.isBefore(suggestion.since());
            if (!alreadySent || lastSent.isEqual(today)) {
                result.add(toResponse(member, billings.get(member.getId()), suggestion.type(), alreadySent));
            }
        });
        result.sort(Comparator
                .comparing((ReminderResponse reminder) -> reminder.member().billing().dueDate())
                .thenComparing(ReminderResponse::member, MemberSummary.byName()));
        return result;
    }

    /** Recordatorios que se le pueden mandar a un socio en este momento, se sugieran hoy o no. */
    public List<ReminderResponse> availableFor(Long memberId) {
        Member member = findActiveMember(memberId);
        MemberBilling billing = billingService.of(member);
        LocalDate today = LocalDate.now(clock);
        List<ReminderLog> logs = logsSince(List.of(memberId), today);

        return availableTypes(billing, today).stream()
                .map(type -> toResponse(member, billing, type, lastSent(logs, member, type) != null))
                .toList();
    }

    /** Envía un recordatorio (o devuelve el enlace para enviarlo) y lo deja registrado. */
    @Transactional
    public ReminderResponse send(ReminderRequest request) {
        Member member = findActiveMember(request.memberId());
        MemberBilling billing = billingService.of(member);
        // La pantalla pudo quedar vieja: que no salga "hoy vence tu cuota" si el socio ya pagó.
        if (!availableTypes(billing, LocalDate.now(clock)).contains(request.type())) {
            throw new BusinessRuleException("Ese recordatorio ya no corresponde: cambió la situación del socio.");
        }
        ReminderResponse reminder = toResponse(member, billing, request.type(), true);
        sender.send(member.getPhone(), reminder.message());
        logRepository.save(new ReminderLog(member, request.type(), clock.instant()));
        return reminder;
    }

    // ----------------------------------------------------------------- auxiliares

    private List<ReminderType> availableTypes(MemberBilling billing, LocalDate today) {
        List<ReminderType> types = new ArrayList<>();
        if (billing.dueDate() != null) {
            types.add(rules.typeFor(billing.dueDate(), today));
        }
        if (billing.hasDebt()) {
            types.add(ReminderType.BALANCE);
        }
        return types;
    }

    private ReminderResponse toResponse(Member member, MemberBilling billing, ReminderType type, boolean sentToday) {
        String message = messages.textFor(type, member.getFirstName(), billing, settingsService.current());
        return new ReminderResponse(MemberSummary.from(member, billing), type, type.label(), message,
                sender.linkFor(member.getPhone(), message).orElse(null), sentToday);
    }

    private List<ReminderLog> logsSince(Collection<Long> memberIds, LocalDate day) {
        Instant from = day.atStartOfDay(clock.getZone()).toInstant();
        return logRepository.findByMemberIdInAndSentAtGreaterThanEqual(memberIds, from);
    }

    /** Último día en que se envió este recordatorio; null si no está entre los registros. */
    private LocalDate lastSent(List<ReminderLog> logs, Member member, ReminderType type) {
        return logs.stream()
                .filter(log -> log.getType() == type && log.getMember().getId().equals(member.getId()))
                .map(log -> LocalDate.ofInstant(log.getSentAt(), clock.getZone()))
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    private Member findActiveMember(Long memberId) {
        return memberRepository.findByIdAndActiveTrue(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un socio activo con id " + memberId + "."));
    }
}
