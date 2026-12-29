package com.megagym.member;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ConsentLinkRepository extends JpaRepository<ConsentLink, Long> {

    Optional<ConsentLink> findByTokenHash(String tokenHash);

    /** Bloquea la fila hasta terminar: si llegan dos respuestas a la vez, la segunda ya lo encuentra usado. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from ConsentLink l where l.tokenHash = :tokenHash")
    Optional<ConsentLink> findByTokenHashForUpdate(String tokenHash);

    @Modifying
    @Query("delete from ConsentLink l where l.memberId = :memberId")
    void deleteByMemberId(Long memberId);
}
