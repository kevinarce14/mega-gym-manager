package com.megagym.fee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.megagym.TestcontainersConfiguration;
import com.megagym.member.Member;
import com.megagym.member.MemberRepository;
import com.megagym.price.PaymentMethod;

import jakarta.persistence.EntityManager;

/** Contra PostgreSQL real: migración V4, relaciones, carga lazy y restricciones. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class FeeRepositoryTest {

    private static final LocalDate MARCH_15 = LocalDate.of(2027, 3, 15);

    @Autowired
    private FeeRepository repository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private EntityManager entityManager;

    private Member member;

    @BeforeEach
    void createMember() {
        member = memberRepository.save(new Member("Ana", "Gómez", "5491130601712", MARCH_15));
    }

    private Fee newFee(LocalDate start, String... payments) {
        Fee fee = new Fee(member, new FeePeriod(start, start.plusMonths(1)),
                new BigDecimal("55000.00"), PaymentMethod.CASH);
        for (String amount : payments) {
            fee.addPayment(new BigDecimal(amount), PaymentMethod.CASH, start);
        }
        return fee;
    }

    /** Manda los cambios a la base y vacía la memoria de JPA, para que lo próximo se lea de verdad. */
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void guardarLaCuotaGuardaSusPagos() {
        Long id = repository.save(newFee(MARCH_15, "20000.00", "10000.00")).getId();
        flushAndClear();

        Fee found = repository.findById(id).orElseThrow();

        assertThat(found.getStatus()).isEqualTo(FeeStatus.PARTIAL);
        assertThat(found.getPeriodEnd()).isEqualTo(LocalDate.of(2027, 4, 15));
        assertThat(found.getPayments()).extracting(Payment::getId).hasSize(2).doesNotContainNull();
        assertThat(found.balance()).isEqualByComparingTo("25000");
    }

    @Test
    void unPagoAgregadoDespuesSeGuardaSolo() {
        Long id = repository.save(newFee(MARCH_15, "20000.00")).getId();
        flushAndClear();

        repository.findById(id).orElseThrow()
                .addPayment(new BigDecimal("35000.00"), PaymentMethod.TRANSFER, MARCH_15.plusDays(5));
        flushAndClear();

        Fee found = repository.findById(id).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(FeeStatus.PAID);
        assertThat(found.getPayments()).extracting(Payment::getPaymentMethod)
                .containsExactly(PaymentMethod.CASH, PaymentMethod.TRANSFER);
    }

    @Test
    void laAnulacionSeGuarda() {
        Long id = repository.save(newFee(MARCH_15, "20000.00")).getId();
        flushAndClear();

        repository.findById(id).orElseThrow().getPayments().getFirst().voidWith("Socio equivocado");
        flushAndClear();

        Fee found = repository.findById(id).orElseThrow();
        assertThat(found.getStatus()).isEqualTo(FeeStatus.VOIDED);
        assertThat(found.getPayments().getFirst().getVoidReason()).isEqualTo("Socio equivocado");
    }

    @Test
    void porDefectoLasRelacionesSonLazy() {
        Long id = repository.save(newFee(MARCH_15, "55000.00")).getId();
        flushAndClear();

        Fee found = repository.findById(id).orElseThrow();

        assertThat(Hibernate.isInitialized(found.getMember())).isFalse();
        // Se consulta con PersistenceUnitUtil: getPayments() devuelve un envoltorio de solo lectura.
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil().isLoaded(found, "payments"))
                .isFalse();
    }

    @Test
    void elHistorialTraeLosPagosEnLaMismaConsulta() {
        repository.save(newFee(MARCH_15, "20000.00", "35000.00"));
        repository.save(newFee(MARCH_15.plusMonths(1), "55000.00"));
        flushAndClear();

        List<Fee> history = repository.findByMemberIdOrderByPeriodStartDescIdDesc(member.getId());

        assertThat(history).extracting(Fee::getPeriodStart)
                .containsExactly(LocalDate.of(2027, 4, 15), MARCH_15); // sin duplicados por el JOIN
        assertThat(history).allSatisfy(fee -> assertThat(entityManager.getEntityManagerFactory()
                .getPersistenceUnitUtil().isLoaded(fee, "payments")).isTrue());
    }

    @Test
    void laUltimaCuotaIgnoraLasAnuladas() {
        repository.save(newFee(MARCH_15, "55000.00"));
        Fee voided = newFee(MARCH_15.plusMonths(1), "55000.00");
        voided.getPayments().getFirst().voidWith("Error");
        repository.save(voided);
        flushAndClear();

        assertThat(repository.findFirstByMemberIdAndStatusNotOrderByPeriodEndDesc(member.getId(), FeeStatus.VOIDED))
                .get().extracting(Fee::getPeriodEnd).isEqualTo(LocalDate.of(2027, 4, 15));
    }

    @Test
    void laBaseRechazaDosCuotasQueArrancanElMismoDia() {
        repository.saveAndFlush(newFee(MARCH_15, "55000.00"));

        assertThatThrownBy(() -> repository.saveAndFlush(newFee(MARCH_15, "55000.00")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void siLaAnteriorEstaAnuladaSePuedeCargarDeNuevo() {
        Fee voided = newFee(MARCH_15, "55000.00");
        voided.getPayments().getFirst().voidWith("Error");
        repository.saveAndFlush(voided);

        assertThat(repository.saveAndFlush(newFee(MARCH_15, "55000.00")).getId()).isNotNull();
    }

    @Test
    void laBaseImpideBorrarUnSocioConCuotas() {
        repository.saveAndFlush(newFee(MARCH_15, "55000.00"));
        flushAndClear(); // sin esto, Hibernate frena el borrado antes de llegar a la base

        assertThatThrownBy(() -> {
            memberRepository.deleteById(member.getId());
            memberRepository.flush();
        }).isInstanceOf(DataIntegrityViolationException.class);
    }
}
