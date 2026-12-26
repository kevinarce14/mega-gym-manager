package com.megagym.settings;

import java.time.Instant;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Configuración del gimnasio. La tabla tiene una sola fila, que crea la migración V8. */
@Entity
@Table(name = "settings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Settings {

    static final Long ID = 1L;

    @Id
    private Long id = ID;

    @Column(nullable = false, length = 80)
    private String gymName;

    private int dueSoonDays;

    private int inactiveAfterMonths;

    private int reminderBeforeDays;

    private int reminderOverdueAfterDays;

    private int reminderOverdueUntilDays;

    @Column(nullable = false, length = 500)
    private String beforeMessage;

    @Column(nullable = false, length = 500)
    private String dueMessage;

    @Column(nullable = false, length = 500)
    private String overdueMessage;

    @Column(nullable = false, length = 500)
    private String balanceMessage;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Settings(SettingsData data) {
        update(data);
    }

    final void update(SettingsData data) {
        this.gymName = data.gymName().trim();
        this.dueSoonDays = data.dueSoonDays();
        this.inactiveAfterMonths = data.inactiveAfterMonths();
        this.reminderBeforeDays = data.reminderBeforeDays();
        this.reminderOverdueAfterDays = data.reminderOverdueAfterDays();
        this.reminderOverdueUntilDays = data.reminderOverdueUntilDays();
        this.beforeMessage = data.beforeMessage().trim();
        this.dueMessage = data.dueMessage().trim();
        this.overdueMessage = data.overdueMessage().trim();
        this.balanceMessage = data.balanceMessage().trim();
    }
}
