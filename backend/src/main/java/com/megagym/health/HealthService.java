package com.megagym.health;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationInfo;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.megagym.health.HealthResponse.Status;

@Service
public class HealthService {

    private final JdbcTemplate jdbcTemplate;
    private final Flyway flyway;
    private final Clock clock;

    // Inyección por constructor: Spring ve que la clase necesita estos tres objetos (beans)
    // y los pasa al crearla. No hace falta @Autowired cuando hay un único constructor.
    public HealthService(JdbcTemplate jdbcTemplate, Flyway flyway, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.flyway = flyway;
        this.clock = clock;
    }

    public HealthResponse check() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        try {
            String dbVersion = jdbcTemplate.queryForObject("SHOW server_version", String.class);
            MigrationInfo current = flyway.info().current();
            String schemaVersion = current != null ? current.getVersion().getVersion() : "sin migraciones";
            return new HealthResponse(Status.UP, "PostgreSQL " + dbVersion, schemaVersion, now);
        } catch (DataAccessException | FlywayException e) {
            return new HealthResponse(Status.DOWN, "Sin conexión con la base de datos", null, now);
        }
    }
}
