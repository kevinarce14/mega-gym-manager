package com.megagym.user;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    /** El username tiene que venir normalizado (AppUser.normalizeUsername). */
    Optional<AppUser> findByUsername(String username);
}
