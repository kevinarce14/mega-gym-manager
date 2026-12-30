package com.megagym.reminder;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.fee.MemberBilling;
import com.megagym.fee.MemberBillingService;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.member.MemberSummary;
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
        Map<Member, ReminderType> suggestions = new HashMap<>();
        for (Member member : members) {
            rules.suggestionFor(billings.get(member.getId()).dueDate(), today, settings)
                    .ifPresent(type -> suggestions.put(member, type));
        }
        if (suggestions.isEmpty()) {
            return List.of();
        }

        List<ReminderLog> logs = logRepository.findByMemberIdInAndDueDateIn(
                suggestions.keySet().stream().map(Member::getId).toList(),
                suggestions.keySet().stream().map(member -> billings.get(member.getId()).dueDate()).distinct().toList());

        List<ReminderResponse> result = new ArrayList<>();
        suggestions.forEach((member, type) -> {
            MemberBilling billing = billings.get(member.getId());
            LocalDate sentOn = sentOn(logs, member, type, billing);
            if (sentOn == null || sentOn.isEqual(today)) {
                result.add(toResponse(member, billing, type, sentOn));
            }
        });
        result.sort(Comparator
                .comparing((ReminderResponse reminder) -> reminder.member().billing().dueDate())
                .thenComparing(ReminderResponse::member, MemberSummary.byName()));
        return result;
    }

    /** Recordatorios de un socio en este momento, se sugieran hoy o no. Incluye los que ya se enviaron. */
    public List<ReminderResponse> availableFor(Long memberId) {
        Member member = findActiveMember(memberId);
        MemberBilling billing = billingService.of(member);

        return availableTypes(billing).stream()
                .map(type -> toResponse(member, billing, type, sentOn(member, type, billing)))
                .toList();
    }

    /**
     * Envía un recordatorio (o devuelve el enlace para enviarlo) y lo deja registrado.
     * Si el de este vencimiento ya se envió, no lo repite: devuelve cuándo salió.
     */
    @Transactional
    public ReminderResponse send(ReminderRequest request) {
        Member member = findActiveMember(request.memberId());
        MemberBilling billing = billingService.of(member);
        ReminderType type = request.type();
        // La pantalla pudo quedar vieja: que no salga "hoy vence tu cuota" si el socio ya pagó.
        if (!availableTypes(billing).contains(type)) {
            throw new BusinessRuleException("Ese recordatorio ya no corresponde: cambió la situación del socio.");
        }
        LocalDate sentOn = sentOn(member, type, billing);
        if (sentOn != null && type.isOncePerFee()) {
            return toResponse(member, billing, type, sentOn);
        }
        ReminderResponse reminder = toResponse(member, billing, type, LocalDate.now(clock));
        sender.send(member.getPhone(), reminder.message());
        logRepository.save(new ReminderLog(member, type, billing.dueDate(), clock.instant()));
        return reminder;
    }

    /** "No lo envié": abrió WhatsApp y no mandó el mensaje. Borra el registro y se puede enviar otra vez. */
    @Transactional
    public void undo(Long memberId, ReminderType type) {
        Member member = findActiveMember(memberId);
        MemberBilling billing = billingService.of(member);
        logRepository.deleteAll(logsOf(member, type, billing));
    }

    // ----------------------------------------------------------------- auxiliares

    private List<ReminderType> availableTypes(MemberBilling billing) {
        List<ReminderType> types = new ArrayList<>();
        rules.availableFor(billing.dueDate(), LocalDate.now(clock), settingsService.current()).ifPresent(types::add);
        if (billing.hasDebt()) {
            types.add(ReminderType.BALANCE);
        }
        return types;
    }

    private ReminderResponse toResponse(Member member, MemberBilling billing, ReminderType type, LocalDate sentOn) {
        String message = messages.textFor(type, member.getFirstName(), billing, settingsService.current());
        return new ReminderResponse(MemberSummary.from(member, billing), type, type.label(), message,
                sender.linkFor(member.getPhone(), message).orElse(null), sentOn);
    }

    /** Envíos que cuentan para este recordatorio: los de este vencimiento o, si es de saldo, los de hoy. */
    private List<ReminderLog> logsOf(Member member, ReminderType type, MemberBilling billing) {
        List<Long> memberIds = List.of(member.getId());
        List<ReminderLog> logs = type.isOncePerFee()
                ? logRepository.findByMemberIdInAndDueDateIn(memberIds, Collections.singleton(billing.dueDate()))
                : logRepository.findByMemberIdInAndSentAtGreaterThanEqual(memberIds,
                        LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant());
        return logs.stream().filter(log -> log.getType() == type).toList();
    }

    private LocalDate sentOn(Member member, ReminderType type, MemberBilling billing) {
        return lastDay(logsOf(member, type, billing).stream());
    }

    /** Lo mismo para una lista ya consultada: una consulta por socio sería el problema N+1. */
    private LocalDate sentOn(List<ReminderLog> logs, Member member, ReminderType type, MemberBilling billing) {
        return lastDay(logs.stream()
                .filter(log -> log.getType() == type && log.getMember().getId().equals(member.getId())
                        && log.getDueDate().isEqual(billing.dueDate())));
    }

    /** Día del último envío; null si no hubo ninguno. */
    private LocalDate lastDay(Stream<ReminderLog> logs) {
        return logs.map(log -> LocalDate.ofInstant(log.getSentAt(), clock.getZone()))
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    private Member findActiveMember(Long memberId) {
        return memberRepository.findByIdAndActiveTrue(memberId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un socio activo con id " + memberId + "."));
    }
}
