package com.megagym.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    /** El username tiene que venir normalizado (AppUser.normalizeUsername). */
    Optional<AppUser> findByUsername(String username);

    /** El email tiene que venir normalizado (AppUser.normalizeEmail). */
    Optional<AppUser> findByEmail(String email);

    Optional<AppUser> findByGoogleSub(String googleSub);

    List<AppUser> findByRole(Role role);

    Optional<AppUser> findByIdAndRole(Long id, Role role);
}
