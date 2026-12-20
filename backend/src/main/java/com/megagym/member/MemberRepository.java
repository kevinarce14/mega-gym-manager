package com.megagym.member;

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

    /** SELECT ... WHERE id = ? AND active = true */
    Optional<Member> findByIdAndActiveTrue(Long id);

    /** ¿Existe algún socio con este DNI? (para validar unicidad al crear) */
    boolean existsByDni(String dni);

    /** ¿Existe OTRO socio con este DNI? (para validar unicidad al editar) */
    boolean existsByDniAndIdNot(String dni, Long id);
}
