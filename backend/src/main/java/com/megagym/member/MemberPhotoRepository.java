package com.megagym.member;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MemberPhotoRepository extends JpaRepository<MemberPhoto, Long> {

    /** Cuándo se cargó la foto, sin traer la imagen de la base. */
    @Query("select photo.updatedAt from MemberPhoto photo where photo.memberId = :memberId")
    Optional<Instant> findUpdatedAt(Long memberId);
}
