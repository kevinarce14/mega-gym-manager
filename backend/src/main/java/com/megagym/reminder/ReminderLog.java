package com.megagym.reminder;

import java.time.Instant;
import java.time.LocalDate;

import com.megagym.member.Member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Recordatorio que el dueño abrió para enviar. Con los enlaces wa.me no se puede saber si después
 * tocó "Enviar" en WhatsApp: se toma como enviado, y si no lo mandó puede deshacerlo.
 */
@Entity
@Table(name = "reminder_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReminderLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false, updatable = false)
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 10)
    private ReminderType type;

    @Column(nullable = false, updatable = false)
    private Instant sentAt;

    /** Vencimiento que avisó; null en los de saldo pendiente. */
    @Column(updatable = false)
    private LocalDate dueDate;

    public ReminderLog(Member member, ReminderType type, LocalDate dueDate, Instant sentAt) {
        this.member = member;
        this.type = type;
        this.dueDate = type.isOncePerFee() ? dueDate : null;
        this.sentAt = sentAt;
    }
}
