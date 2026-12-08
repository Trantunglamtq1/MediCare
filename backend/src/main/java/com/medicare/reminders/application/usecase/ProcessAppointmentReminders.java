package com.medicare.reminders.application.usecase;

import com.medicare.reminders.application.model.ReminderNotificationIntent;
import com.medicare.reminders.application.port.out.*;

public final class ProcessAppointmentReminders {
    private final AppointmentReminderRepository repository;
    private final ReminderNotificationPort notifications;

    public ProcessAppointmentReminders(AppointmentReminderRepository repository, ReminderNotificationPort notifications) {
        this.repository = repository;
        this.notifications = notifications;
    }

    public int process(long now, int limit) {
        if (now <= 0 || limit < 1 || limit > 100) throw new IllegalArgumentException("INVALID_INPUT");
        int processed = 0;
        for (long userId : repository.enabledUsers()) {
            var reconciliation = repository.reconcile(userId, now);
            reconciliation.cancelledKeys().forEach(key -> notifications.cancelPending(key, now));
            for (var candidate : reconciliation.due()) {
                if (processed >= limit) return processed;
                var intent = new ReminderNotificationIntent(candidate.userId(), "Appointment reminder",
                        "Your appointment reminder is due", candidate.dedupKey(), candidate.reminderAt(), now);
                var notificationId = notifications.enqueue(intent);
                if (notificationId.isPresent()) {
                    repository.markEnqueued(candidate.id(), notificationId.get(), now);
                    processed++;
                }
            }
        }
        return processed;
    }
}
