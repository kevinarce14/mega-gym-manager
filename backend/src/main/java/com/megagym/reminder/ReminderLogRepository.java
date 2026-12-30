package com.megagym.reminder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReminderLogRepository extends JpaRepository<ReminderLog, Long> {

    /** Recordatorios enviados a estos socios desde un momento dado. */
    List<ReminderLog> findByMemberIdInAndSentAtGreaterThanEqual(Collection<Long> memberIds, Instant from);

    /** Recordatorios de estos vencimientos, enviados cualquier día. */
    List<ReminderLog> findByMemberIdInAndDueDateIn(Collection<Long> memberIds, Collection<LocalDate> dueDates);
}
