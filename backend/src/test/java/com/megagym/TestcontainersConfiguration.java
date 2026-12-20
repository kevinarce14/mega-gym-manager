package com.megagym;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Levanta un PostgreSQL descartable en Docker para los tests.
 *
 * @ServiceConnection hace que Spring use este contenedor como datasource,
 * reemplazando la conexión del .env. Así los tests nunca tocan la base de desarrollo.
 * Uso: @Import(TestcontainersConfiguration.class) en la clase de test.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        // Misma versión mayor que en desarrollo y producción (Neon).
        return new PostgreSQLContainer(DockerImageName.parse("postgres:17-alpine"));
    }
}
