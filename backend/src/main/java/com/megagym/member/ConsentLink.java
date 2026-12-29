package com.megagym.member;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Enlace del QR: identifica al socio, vence rápido y sirve una sola vez. */
@Entity
@Table(name = "consent_links")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConsentLink {

    static final int MAX_FAILED_ATTEMPTS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long memberId;

    @Column(nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Column(updatable = false)
    private boolean minor;

    @Column(nullable = false, updatable = false)
    private Instant expiresAt;

    private int failedAttempts;

    private Instant usedAt;

    ConsentLink(Long memberId, String tokenHash, boolean minor, Instant expiresAt) {
        this.memberId = memberId;
        this.tokenHash = tokenHash;
        this.minor = minor;
        this.expiresAt = expiresAt;
    }

    boolean isUsable(Instant now) {
        return usedAt == null && failedAttempts < MAX_FAILED_ATTEMPTS && now.isBefore(expiresAt);
    }

    void registerWrongDni() {
        failedAttempts++;
    }

    void markUsed(Instant now) {
        usedAt = now;
    }
}
