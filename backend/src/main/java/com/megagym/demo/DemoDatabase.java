package com.megagym.demo;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Prepara la base de la demo y protege a las demás.
 *
 * @Profile("demo"): Spring crea estas piezas solo si el perfil está activo. En el uso normal y en
 * producción no existen. Es parecido a importar un módulo de NestJS según el entorno.
 */
@Configuration
@Profile("demo")
public class DemoDatabase {

    static final String REQUIRED_SUFFIX = "_demo";

    /** Reemplaza el paso de migraciones de Spring Boot: antes de tocar la base, comprueba que sea la de demo. */
    @Bean
    FlywayMigrationStrategy demoMigrationStrategy(DemoProperties properties, DataSource dataSource) {
        return flyway -> {
            requireDemo(dataSource);
            requireDemo(flyway.getConfiguration().getDataSource()); // Flyway puede tener su propia conexión
            if (properties.startsFromScratch()) {
                flyway.clean(); // borra todas las tablas
            }
            flyway.migrate();
        };
    }

    /** Le pregunta el nombre a la propia base, en vez de confiar en lo que diga la configuración. */
    static void requireDemo(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            String name = connection.getCatalog();
            if (name == null || !name.endsWith(REQUIRED_SUFFIX)) {
                throw new IllegalStateException("El perfil demo solo funciona con una base cuyo nombre termine en \""
                        + REQUIRED_SUFFIX + "\", y está conectado a \"" + name + "\". No se modificó nada.");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo conectar a la base de la demo. "
                    + "Iniciala con demo.cmd, que la crea si no existe.", e);
        }
    }
}
