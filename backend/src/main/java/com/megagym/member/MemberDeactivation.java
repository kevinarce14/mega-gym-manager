package com.megagym.member;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/** Baja de un socio, con la fecha en que volvió si se lo reactivó. */
@Entity
@Table(name = "member_deactivations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberDeactivation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false, updatable = false)
    private Member member;

    @Column(nullable = false, updatable = false)
    private LocalDate deactivatedOn;

    private LocalDate reactivatedOn;

    public MemberDeactivation(Member member, LocalDate deactivatedOn) {
        this.member = member;
        this.deactivatedOn = deactivatedOn;
    }

    public void reactivatedOn(LocalDate date) {
        this.reactivatedOn = date;
    }
}
