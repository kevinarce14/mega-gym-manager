package com.megagym.member;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Repositorio de socios. Es solo una interfaz: Spring Data genera la implementación al arrancar.
 *
 * JpaRepository<Member, Long> ya trae save, findById, findAll, deleteById, count, etc.
 * JpaSpecificationExecutor<Member> agrega findAll(Specification, Sort) para consultas con filtros dinámicos.
 * Los métodos de abajo se implementan a partir de su NOMBRE (query derivation).
 */
public interface MemberRepository extends JpaRepository<Member, Long>, JpaSpecificationExecutor<Member> {

    /** SELECT ... WHERE active = true */
    List<Member> findByActiveTrue();

    /** Socios dados de alta entre dos fechas (inclusive), activos o no. */
    List<Member> findByJoinedAtBetween(LocalDate from, LocalDate to);

    /** SELECT ... WHERE id = ? AND active = true */
    Optional<Member> findByIdAndActiveTrue(Long id);

    /** El socio con este DNI, activo o dado de baja (para validar unicidad al crear). */
    Optional<Member> findByDni(String dni);

    /** OTRO socio con este DNI, activo o dado de baja (para validar unicidad al editar). */
    Optional<Member> findByDniAndIdNot(String dni, Long id);
}
