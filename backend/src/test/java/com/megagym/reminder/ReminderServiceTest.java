package com.megagym.reminder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.megagym.TestcontainersConfiguration;
import com.megagym.common.exception.BusinessRuleException;
import com.megagym.common.exception.ResourceNotFoundException;
import com.megagym.fee.BillingProperties;
import com.megagym.fee.BillingRules;
import com.megagym.fee.Fee;
import com.megagym.fee.FeePeriod;
import com.megagym.fee.FeeRepository;
import com.megagym.fee.LateFeeStart;
import com.megagym.fee.MemberBillingService;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.price.PaymentMethod;
import com.megagym.settings.SettingsRepository;
import com.megagym.settings.SettingsService;
import com.megagym.settings.TestSettings;

/** Recordatorios contra PostgreSQL real. "Hoy" es el 15/03/2027 a las 22 (en UTC ya es 16). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class ReminderServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Argentina/Buenos_Aires");
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 15);

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private FeeRepository feeRepository;

    @Autowired
    private ReminderLogRepository logRepository;

    @Autowired
    private SettingsRepository settingsRepository;

    private ReminderService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atTime(22, 0).atZone(ZONE).toInstant(), ZONE);
        BillingRules billingRules = new BillingRules(new BillingProperties(LateFeeStart.PAYMENT_DATE));
        SettingsService settingsService = new SettingsService(settingsRepository);
        settingsService.update(TestSettings.data());
        service = new ReminderService(memberRepository,
                new MemberBillingService(feeRepository, billingRules, settingsService, clock), logRepository,
                new ReminderRules(), new ReminderMessages(), new WhatsAppLinkSender(), settingsService, clock);
    }

    private Member member(String lastName, LocalDate dueDate) {
        return member(lastName, dueDate, "55000");
    }

    private Member member(String lastName, LocalDate dueDate, String paid) {
        Member member = memberRepository.save(new Member("Ana", lastName, "5491130601712", LocalDate.of(2027, 1, 1)));
        if (dueDate != null) {
            LocalDate start = dueDate.minusMonths(1);
            Fee fee = new Fee(member, new FeePeriod(start, dueDate), new BigDecimal("55000.00"), PaymentMethod.CASH);
            fee.addPayment(new BigDecimal(paid), PaymentMethod.CASH, start);
            feeRepository.save(fee);
        }
        return member;
    }

    private void sentOn(Member member, ReminderType type, LocalDate day) {
        logRepository.save(new ReminderLog(member, type, day.atTime(23, 0).atZone(ZONE).toInstant()));
    }

    private List<String> todayNames() {
        return service.today().stream().map(reminder -> reminder.member().lastName()).toList();
    }

    @Test
    void listaLosDeHoyConLosMasAtrasadosPrimero() {
        member("Lejos", TODAY.plusDays(4));
        member("Porvencer", TODAY.plusDays(3));
        member("Zeta", TODAY);
        member("Álvarez", TODAY);
        member("Vencido", TODAY.minusDays(3));
        member("Nuevo", null);
        member("Debaja", TODAY).deactivate();

        assertThat(service.today()).extracting(r -> r.member().lastName() + " " + r.type())
                .containsExactly("Vencido OVERDUE", "Álvarez DUE", "Zeta DUE", "Porvencer BEFORE");
    }

    @Test
    void sinNadaParaAvisarLaListaEstaVacia() {
        member("Lejos", TODAY.plusDays(20));

        assertThat(service.today()).isEmpty();
    }

    @Test
    void elEnviadoHoySigueMarcadoYElDeAyerYaNoAparece() {
        sentOn(member("Hoy", TODAY.plusDays(2)), ReminderType.BEFORE, TODAY);
        sentOn(member("Ayer", TODAY.plusDays(2)), ReminderType.BEFORE, TODAY.minusDays(1));

        assertThat(todayNames()).containsExactly("Hoy");
        assertThat(service.today().getFirst().sentToday()).isTrue();
    }

    @Test
    void unAvisoDeOtroTipoODeLaCuotaAnteriorNoTapaElDeHoy() {
        sentOn(member("Otrotipo", TODAY), ReminderType.BEFORE, TODAY.minusDays(3));
        sentOn(member("Anterior", TODAY.plusDays(2)), ReminderType.BEFORE, TODAY.minusDays(27));

        assertThat(todayNames()).containsExactly("Otrotipo", "Anterior");
        assertThat(service.today()).noneMatch(ReminderResponse::sentToday);
    }

    @Test
    void enviarRegistraYDevuelveElEnlaceCodificado() {
        Member member = member("Gómez", TODAY.plusDays(2));

        ReminderResponse sent = service.send(new ReminderRequest(member.getId(), ReminderType.BEFORE));

        assertThat(sent.link()).isEqualTo("https://wa.me/5491130601712?text=Ana%20vence%2017%2F03%2F2027");
        assertThat(sent.sentToday()).isTrue();
        assertThat(service.today()).singleElement().matches(ReminderResponse::sentToday);
        assertThat(service.availableFor(member.getId())).singleElement().matches(ReminderResponse::sentToday);
    }

    @Test
    void elSocioConDeudaTieneTambienElDeSaldo() {
        Member member = member("Deudor", TODAY.plusDays(20), "20000");

        assertThat(service.availableFor(member.getId())).extracting(ReminderResponse::type, ReminderResponse::message)
                .containsExactly(
                        tuple(ReminderType.BEFORE, "Ana vence 04/04/2027"),
                        tuple(ReminderType.BALANCE, "$35.000"));
    }

    @Test
    void elQueNuncaPagoNoTieneRecordatorios() {
        assertThat(service.availableFor(member("Nuevo", null).getId())).isEmpty();
    }

    @Test
    void noEnviaUnRecordatorioQueNoCorresponde() {
        Long id = member("Aldia", TODAY.plusDays(20)).getId();

        assertThatThrownBy(() -> service.send(new ReminderRequest(id, ReminderType.OVERDUE)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.send(new ReminderRequest(id, ReminderType.BALANCE)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(logRepository.count()).isZero();
    }

    @Test
    void noEnviaAUnSocioDadoDeBaja() {
        Member member = member("Debaja", TODAY);
        member.deactivate();

        assertThatThrownBy(() -> service.send(new ReminderRequest(member.getId(), ReminderType.DUE)))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
