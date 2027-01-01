package com.megagym.member;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.megagym.user.Authored;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entidad JPA: representa una fila de la tabla "members".
 *
 * Los nombres de columna se deducen solos: Spring Boot convierte camelCase a snake_case
 * (firstName -> first_name), así que no hace falta @Column(name = ...).
 *
 * No se expone en la API: los controllers devuelven DTOs.
 */
@Entity
@Table(name = "members")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA necesita un constructor sin argumentos
public class Member extends Authored {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // el id lo genera PostgreSQL
    @Setter(AccessLevel.NONE)
    private Long id;

    @Column(nullable = false, length = 80)
    private String firstName;

    @Column(nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(length = 8, unique = true)
    private String dni;

    private LocalDate birthDate;

    @Column(length = 120)
    private String email;

    private String notes;

    private boolean hasPhoto;

    @Column(nullable = false)
    private LocalDate joinedAt;

    @Setter(AccessLevel.NONE) // solo cambia con deactivate() y reactivate()
    private boolean active = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    @Setter(AccessLevel.NONE)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    @Setter(AccessLevel.NONE)
    private Instant updatedAt;

    public Member(String firstName, String lastName, String phone, LocalDate joinedAt) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.phone = phone;
        this.joinedAt = joinedAt;
    }

    /** Baja lógica: el socio deja de aparecer, pero sus pagos se conservan. */
    public void deactivate() {
        this.active = false;
    }

    /** El socio volvió: aparece de nuevo, con sus datos y su historial de pagos. */
    public void reactivate() {
        this.active = true;
    }

    /** Registro incompleto: falta el DNI (sección 5.1). */
    public boolean isIncomplete() {
        return dni == null;
    }
}
