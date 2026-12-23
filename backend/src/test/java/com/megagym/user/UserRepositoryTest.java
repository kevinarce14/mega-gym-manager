package com.megagym.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.megagym.TestcontainersConfiguration;

/** Contra PostgreSQL real: verifica la migración V5 y sus restricciones. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository repository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void guardaYBuscaPorUsername() {
        repository.saveAndFlush(new AppUser("Admin", "$2a$10$hash", Role.ADMIN));

        var found = repository.findByUsername("admin").orElseThrow();

        assertThat(found.getId()).isNotNull();
        assertThat(found.getRole()).isEqualTo(Role.ADMIN);
        assertThat(found.isActive()).isTrue();
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void elUsernameEsUnico() {
        repository.saveAndFlush(new AppUser("admin", "$2a$10$hash", Role.ADMIN));

        assertThatThrownBy(() -> repository.saveAndFlush(new AppUser("ADMIN", "$2a$10$otro", Role.ADMIN)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // Un INSERT inválido por test: en PostgreSQL, después de un error la transacción queda abortada
    // y rechaza cualquier otra sentencia (y @DataJpaTest corre cada test en una sola transacción).

    @Test
    void laBaseRechazaUsernamesConMayusculas() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO users (username, password_hash, role) VALUES ('Admin', 'x', 'ADMIN')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void laBaseRechazaRolesDesconocidos() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO users (username, password_hash, role) VALUES ('admin', 'x', 'ROOT')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
