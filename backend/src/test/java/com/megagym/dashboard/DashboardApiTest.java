package com.megagym.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.transaction.annotation.Transactional;

import com.megagym.TestcontainersConfiguration;
import com.megagym.fee.Fee;
import com.megagym.fee.FeePeriod;
import com.megagym.fee.FeeRepository;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.price.PaymentMethod;

/** El panel con la aplicación completa. Cada test se deshace al terminar (@Transactional). */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(roles = "ADMIN")
@Transactional
class DashboardApiTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private FeeRepository feeRepository;

    @Autowired
    private Clock clock;

    private Member member(String lastName, int dueInDays, String paid) {
        Member member = memberRepository.save(
                new Member("Ana", lastName, "5491130601712", LocalDate.now(clock).minusYears(1)));
        LocalDate dueDate = LocalDate.now(clock).plusDays(dueInDays);
        Fee fee = new Fee(member, new FeePeriod(dueDate.minusMonths(1), dueDate),
                new BigDecimal("55000.00"), PaymentMethod.CASH);
        fee.addPayment(new BigDecimal(paid), PaymentMethod.CASH, dueDate.minusMonths(1));
        feeRepository.save(fee);
        return member;
    }

    @Test
    void cuentaLosSociosActivosYTraeLosRecordatorios() {
        // Otros tests comparten esta base y dejan socios cargados: se dan de baja dentro de la transacción.
        memberRepository.findByActiveTrue().forEach(Member::deactivate);

        member("Aldia", 20, "55000").setDni("30111222");
        member("Deudor", 20, "20000");
        member("Porvencer", 1, "55000");
        member("Vencido", -5, "55000");
        member("Inactivo", -100, "20000");
        member("Debaja", 1, "20000").deactivate();

        var result = mvc.get().uri("/api/dashboard").exchange();

        assertThat(result).hasStatusOk().bodyJson().extractingPath("$.members").asMap()
                .containsEntry("upToDate", 2)
                .containsEntry("dueSoon", 1)
                .containsEntry("overdue", 1)
                .containsEntry("inactive", 1)
                .containsEntry("withDebt", 2)
                .containsEntry("incomplete", 4);
        assertThat(result).bodyJson().extractingPath("$.reminders[*].member.lastName").asArray()
                .containsExactly("Vencido", "Porvencer");
    }
}
