package com.megagym.config;

import java.util.Optional;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.megagym.user.AppUser;
import com.megagym.user.AuthenticatedUser;

import jakarta.persistence.EntityManager;

/** Activa @CreatedBy (ver Authored) y le dice a Spring Data quién es el usuario actual. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {

    /**
     * SecurityContextHolder guarda el usuario de la request en el hilo que la atiende, y se puede leer desde
     * cualquier lado. En NestJS haría falta AsyncLocalStorage o un provider con scope REQUEST.
     *
     * getReference() no consulta la base: devuelve una referencia con el id, que alcanza para la clave foránea.
     * Sin sesión (la carga de datos de la demo) no hay usuario, y created_by queda en NULL.
     */
    @Bean
    public AuditorAware<AppUser> currentUser(EntityManager entityManager) {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            return authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user
                    ? Optional.of(entityManager.getReference(AppUser.class, user.getId()))
                    : Optional.empty();
        };
    }
}
