package com.megagym.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el usuario administrador (el dueño) al arrancar la aplicación.
 *
 * ApplicationRunner: Spring llama a run() una sola vez, cuando la aplicación ya arrancó
 * (base conectada y migraciones de Flyway aplicadas). Es el equivalente a onApplicationBootstrap
 * de NestJS o a un script "seed" que corre solo.
 *
 * Reglas:
 * - Si la tabla users está vacía, crea el admin con ADMIN_USERNAME y ADMIN_PASSWORD.
 * - Si ya hay usuarios, NO toca nada: la contraseña que el dueño cambió desde Configuración se respeta
 *   aunque la variable de entorno tenga otra.
 * - Si ADMIN_RESET_PASSWORD=true, pisa la contraseña del admin con la de la variable (recuperación).
 */
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    static final int MIN_PASSWORD_LENGTH = 8;
    // BCrypt solo usa los primeros 72 bytes; Spring Security rechaza contraseñas más largas.
    static final int MAX_PASSWORD_LENGTH = 72;
    static final int MAX_USERNAME_LENGTH = 50;

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties properties;

    public AdminInitializer(UserRepository repository, PasswordEncoder passwordEncoder, AdminProperties properties) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isConfigured()) {
            if (repository.count() == 0) {
                log.warn("No hay ningún usuario para iniciar sesión. Definí ADMIN_USERNAME y ADMIN_PASSWORD "
                        + "en las variables de entorno (o en el .env) y reiniciá la aplicación.");
            }
            return;
        }
        validate();

        String username = AppUser.normalizeUsername(properties.username());

        if (repository.count() == 0) {
            repository.save(new AppUser(username, passwordEncoder.encode(properties.password()), Role.ADMIN));
            log.info("Usuario administrador \"{}\" creado.", username);
            return;
        }

        if (properties.resetPassword()) {
            repository.findByUsername(username).ifPresentOrElse(
                    user -> {
                        user.changePasswordHash(passwordEncoder.encode(properties.password()));
                        log.warn("Se restableció la contraseña de \"{}\" desde ADMIN_PASSWORD. "
                                + "Volvé a poner ADMIN_RESET_PASSWORD=false.", username);
                    },
                    () -> log.warn("ADMIN_RESET_PASSWORD=true, pero no existe el usuario \"{}\". No se cambió nada.",
                            username));
        }
    }

    /** Una configuración inválida corta el arranque: mejor enterarse en el deploy que en el mostrador. */
    private void validate() {
        if (properties.username().strip().length() > MAX_USERNAME_LENGTH) {
            throw new IllegalStateException(
                    "ADMIN_USERNAME no puede tener más de " + MAX_USERNAME_LENGTH + " caracteres.");
        }
        int length = properties.password().length();
        if (length < MIN_PASSWORD_LENGTH || length > MAX_PASSWORD_LENGTH) {
            throw new IllegalStateException("ADMIN_PASSWORD tiene que tener entre " + MIN_PASSWORD_LENGTH
                    + " y " + MAX_PASSWORD_LENGTH + " caracteres.");
        }
    }
}
