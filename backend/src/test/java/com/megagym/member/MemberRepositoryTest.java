package com.megagym.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.megagym.TestcontainersConfiguration;

/**
 * Test de la capa de persistencia contra un PostgreSQL real (Testcontainers).
 * Verifica que la entidad coincide con la migración y que las consultas derivadas funcionan.
 * Cada test corre en una transacción que se deshace al terminar.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE) // usar Postgres, no una base en memoria
@Import(TestcontainersConfiguration.class)
class MemberRepositoryTest {

    @Autowired
    private MemberRepository repository;

    private Member newMember(String dni) {
        Member member = new Member("Juan", "Pérez", "5491130601712", LocalDate.of(2026, 12, 1));
        member.setDni(dni);
        return member;
    }

    @Test
    void guardaUnSocioConValoresPorDefecto() {
        Member saved = repository.saveAndFlush(newMember(null));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.isActive()).isTrue();
        assertThat(saved.isIncomplete()).isTrue();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void findByIdAndActiveTrueNoDevuelveSociosDadosDeBaja() {
        Member member = newMember("30111222");
        member.deactivate();
        Member saved = repository.saveAndFlush(member);

        assertThat(repository.findById(saved.getId())).isPresent();
        assertThat(repository.findByIdAndActiveTrue(saved.getId())).isEmpty();
    }

    @Test
    void buscaPorDniYExcluyeAlMismoSocioAlEditar() {
        Member saved = repository.saveAndFlush(newMember("30111222"));

        assertThat(repository.findByDni("30111222")).contains(saved);
        assertThat(repository.findByDni("99999999")).isEmpty();
        // El mismo socio no cuenta como duplicado de sí mismo (caso "editar")
        assertThat(repository.findByDniAndIdNot("30111222", saved.getId())).isEmpty();
    }

    @Test
    void laBaseRechazaDniDuplicado() {
        repository.saveAndFlush(newMember("30111222"));

        assertThatThrownBy(() -> repository.saveAndFlush(newMember("30111222")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void laBaseRechazaTelefonoSinNormalizar() {
        Member member = new Member("Ana", "Gómez", "11 3060-1712", LocalDate.of(2026, 12, 1));

        assertThatThrownBy(() -> repository.saveAndFlush(member))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
