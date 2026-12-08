package com.medicare.reminders;

import com.medicare.reminders.application.model.*;
import com.medicare.reminders.application.port.out.*;
import com.medicare.reminders.application.usecase.ProcessAppointmentReminders;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

class ReminderProcessingTests {
    @Test void processesDueReminderThroughF16PortAndHonorsLimit() {
        var repository = new FakeRepository();
        var notifications = new FakeNotifications();
        var use = new ProcessAppointmentReminders(repository, notifications);
        assertThat(use.process(100, 10)).isEqualTo(1);
        assertThat(notifications.enqueued).hasSize(1);
        assertThat(repository.enqueuedId).isEqualTo(11L);
        assertThat(use.process(100, 10)).isZero();
        assertThat(notifications.enqueued).hasSize(1);
    }

    @Test void cancelsStalePendingKeysBeforeProcessing() {
        var repository = new FakeRepository();
        repository.reconciliation = new ReminderReconciliation(List.of(), List.of("old-key"));
        var notifications = new FakeNotifications();
        new ProcessAppointmentReminders(repository, notifications).process(100, 10);
        assertThat(notifications.cancelled).containsExactly("old-key");
    }

    private static final class FakeRepository implements AppointmentReminderRepository {
        ReminderReconciliation reconciliation = new ReminderReconciliation(List.of(
                new ReminderCandidate(1, 7, "appointment", 9, 100, 40, "UTC", 60, "appointment-reminder:appointment:9:100:60", null)), List.of());
        long enqueuedId;
        boolean consumed;
        public AppointmentReminderSettings settings(long userId) { return new AppointmentReminderSettings(userId, true, "UTC", 60, 100); }
        public AppointmentReminderSettings saveSettings(AppointmentReminderSettings value) { return value; }
        public List<Long> enabledUsers() { return List.of(7L); }
        public ReminderReconciliation reconcile(long userId, long now) {
            if (consumed) return new ReminderReconciliation(List.of(), reconciliation.cancelledKeys());
            return reconciliation;
        }
        public ReminderPage list(long userId, int page, int size) { return new ReminderPage(List.of(), page, size, 0); }
        public void markEnqueued(long reminderId, long notificationId, long now) { enqueuedId = notificationId; consumed = true; }
    }

    private static final class FakeNotifications implements ReminderNotificationPort {
        final List<ReminderNotificationIntent> enqueued = new ArrayList<>();
        final List<String> cancelled = new ArrayList<>();
        public Optional<Long> enqueue(ReminderNotificationIntent intent) { enqueued.add(intent); return Optional.of(11L); }
        public void cancelPending(String dedupKey, long now) { cancelled.add(dedupKey); }
    }
}
