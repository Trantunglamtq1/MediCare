package com.medicare.reminders;

import com.medicare.reminders.application.model.*;
import com.medicare.reminders.application.port.out.*;
import com.medicare.reminders.application.usecase.ManageAppointmentReminderSettings;
import com.medicare.reminders.domain.ReminderActor;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

class ReminderUseCaseTests {
    private static final ReminderActor PATIENT = new ReminderActor(7, Set.of("patient"));

    @Test void defaultsAndSettingsValidationArePatientScoped() {
        var repository = new FakeRepository();
        var use = new ManageAppointmentReminderSettings(repository, new FakeNotifications());
        assertThat(use.get(PATIENT).enabled()).isFalse();
        assertThat(use.get(PATIENT).timezone()).isEqualTo("UTC");
        assertThat(use.get(PATIENT).leadMinutes()).isEqualTo(1440);
        assertThatThrownBy(() -> use.update(PATIENT, true, "Not/AZone", 60, 100)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> use.update(new ReminderActor(7, Set.of("doctor")), true, "UTC", 60, 100))
                .hasMessage("FORBIDDEN");
    }

    private static final class FakeRepository implements AppointmentReminderRepository {
        AppointmentReminderSettings settings;
        public AppointmentReminderSettings settings(long userId) { return settings == null ? new AppointmentReminderSettings(userId, false, "UTC", 1440, 100) : settings; }
        public AppointmentReminderSettings saveSettings(AppointmentReminderSettings value) { return settings = value; }
        public List<Long> enabledUsers() { return List.of(); }
        public ReminderReconciliation reconcile(long userId, long now) { return new ReminderReconciliation(List.of(), List.of()); }
        public ReminderPage list(long userId, int page, int size) { return new ReminderPage(List.of(), page, size, 0); }
        public void markEnqueued(long reminderId, long notificationId, long now) {}
    }

    private static final class FakeNotifications implements ReminderNotificationPort {
        public Optional<Long> enqueue(ReminderNotificationIntent intent) { return Optional.empty(); }
        public void cancelPending(String dedupKey, long now) {}
    }
}
