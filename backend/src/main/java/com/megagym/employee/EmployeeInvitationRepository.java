package com.megagym.employee;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface EmployeeInvitationRepository extends JpaRepository<EmployeeInvitation, Long> {

    Optional<EmployeeInvitation> findByTokenHash(String tokenHash);

    /** Bloquea la fila hasta terminar: si dos personas usan el código a la vez, la segunda ya lo encuentra usado. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from EmployeeInvitation i where i.tokenHash = :tokenHash")
    Optional<EmployeeInvitation> findByTokenHashForUpdate(String tokenHash);

    @Modifying
    @Query("delete from EmployeeInvitation i where i.expiresAt < :now")
    void deleteExpired(Instant now);
}
