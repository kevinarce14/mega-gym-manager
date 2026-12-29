package com.megagym.member;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.Repository;

/** Extiende Repository y no JpaRepository a propósito: así no existe ningún método para borrar decisiones. */
public interface PhotoConsentRepository extends Repository<PhotoConsent, Long> {

    PhotoConsent save(PhotoConsent consent);

    /** La decisión vigente de un socio. Vacío = todavía no se le preguntó. */
    Optional<PhotoConsent> findFirstByMemberIdOrderByIdDesc(Long memberId);

    /** Todas sus decisiones, de la más nueva a la más vieja. */
    List<PhotoConsent> findByMemberIdOrderByIdDesc(Long memberId);
}
