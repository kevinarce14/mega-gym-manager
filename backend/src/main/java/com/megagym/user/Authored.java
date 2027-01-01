package com.megagym.user;

import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;

/**
 * Base de las entidades que guardan quién las registró (columna created_by).
 *
 * @MappedSuperclass: no es una tabla; las entidades que la extienden heredan la columna en la suya.
 *
 * @CreatedBy lo completa Spring Data solo, al guardar por primera vez (ver JpaAuditingConfig). Nadie lo
 * escribe a mano: así no hay forma de olvidarse ni de registrar algo a nombre de otro.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class Authored {

    @CreatedBy
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", updatable = false)
    private AppUser createdBy;

    /** El nombre de quien lo registró; null si es anterior a que se guardara este dato. */
    public String registeredBy() {
        return createdBy == null ? null : createdBy.getUsername();
    }
}
