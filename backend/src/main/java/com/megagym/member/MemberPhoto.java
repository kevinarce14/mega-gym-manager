package com.megagym.member;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Foto de un socio. El id es el del propio socio (no se genera): cada uno tiene como mucho una foto.
 *
 * Member no tiene una relación hacia esta entidad a propósito: así es imposible cargar las
 * imágenes sin querer al listar socios.
 */
@Entity
@Table(name = "member_photos")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberPhoto {

    @Id
    private Long memberId;

    // byte[] se guarda como BYTEA. Sin @Lob: en PostgreSQL usaría "large objects", que van en otra tabla del sistema.
    @Column(nullable = false)
    private byte[] content;

    @Column(nullable = false, length = 20)
    private String contentType;

    @Column(nullable = false)
    private int sizeBytes;

    @Column(nullable = false)
    private Instant updatedAt;

    public MemberPhoto(Long memberId, byte[] content, PhotoFormat format, Instant updatedAt) {
        this.memberId = memberId;
        this.content = content;
        this.contentType = format.contentType();
        this.sizeBytes = content.length;
        this.updatedAt = updatedAt;
    }
}
