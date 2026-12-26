package com.megagym.member;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Las consultas de los reportes ignoran las bajas que se deshicieron el mismo día: son errores de carga.
 * "join fetch" trae también al socio, para no hacer una consulta por cada uno.
 */
public interface MemberDeactivationRepository extends JpaRepository<MemberDeactivation, Long> {

    /** La baja vigente de un socio, si está dado de baja. */
    Optional<MemberDeactivation> findByMemberIdAndReactivatedOnIsNull(Long memberId);

    @Query("""
            select d from MemberDeactivation d join fetch d.member
            where d.deactivatedOn between :from and :to
              and (d.reactivatedOn is null or d.reactivatedOn > d.deactivatedOn)
            """)
    List<MemberDeactivation> findDeactivatedBetween(LocalDate from, LocalDate to);

    @Query("""
            select d from MemberDeactivation d join fetch d.member
            where d.reactivatedOn between :from and :to and d.reactivatedOn > d.deactivatedOn
            """)
    List<MemberDeactivation> findReactivatedBetween(LocalDate from, LocalDate to);
}
