package com.megagym.member;

import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Lo que decidió un socio sobre su foto. Es la prueba del consentimiento, así que no se modifica:
 * si cambia de idea se agrega otra decisión, y la vigente es la última.
 *
 * @Immutable: Hibernate la inserta y la lee, pero nunca hace un UPDATE, aunque alguien cambie un campo.
 */
@Entity
@Immutable
@Table(name = "photo_consents")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PhotoConsent {

    /** Versión vigente del aviso. Si cambia el texto hay que subirla: lo ya aceptado queda con la suya. */
    public static final int NOTICE_VERSION = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    private boolean accepted;

    @Column(nullable = false)
    private LocalDate decidedOn;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private ConsentMethod method;

    private Integer noticeVersion;

    /** El texto exacto que vio, si aceptó desde el teléfono. En papel está en la hoja firmada. */
    private String noticeText;

    @Column(length = 160)
    private String guardianName;

    @Column(length = 8)
    private String guardianDni;

    @Column(nullable = false)
    private Instant createdAt;

    /** El socio aceptó, o un adulto por él. guardianName y guardianDni van los dos o ninguno. */
    static PhotoConsent accepted(Long memberId, ConsentMethod method, LocalDate decidedOn,
            String guardianName, String guardianDni, Instant now) {
        PhotoConsent consent = new PhotoConsent(memberId, true, decidedOn, now);
        consent.method = method;
        consent.noticeVersion = NOTICE_VERSION;
        consent.guardianName = guardianName;
        consent.guardianDni = guardianDni;
        return consent;
    }

    /** Aceptó desde el teléfono: se guarda también el texto que leyó. */
    static PhotoConsent acceptedByLink(Long memberId, String noticeText, LocalDate decidedOn,
            String guardianName, String guardianDni, Instant now) {
        PhotoConsent consent = accepted(memberId, ConsentMethod.DIGITAL, decidedOn, guardianName, guardianDni, now);
        consent.noticeText = noticeText;
        return consent;
    }

    /** El socio no quiso foto, o retiró su permiso. */
    static PhotoConsent declined(Long memberId, LocalDate decidedOn, Instant now) {
        return new PhotoConsent(memberId, false, decidedOn, now);
    }

    private PhotoConsent(Long memberId, boolean accepted, LocalDate decidedOn, Instant createdAt) {
        this.memberId = memberId;
        this.accepted = accepted;
        this.decidedOn = decidedOn;
        this.createdAt = createdAt;
    }
}
