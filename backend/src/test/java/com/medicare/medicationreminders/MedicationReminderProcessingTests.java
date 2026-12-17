package com.medicare.medicationreminders;

import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.application.port.out.*;
import com.medicare.medicationreminders.application.usecase.ProcessMedicationReminders;
import com.medicare.medicationreminders.domain.MedicationReminderPlanDraft;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.*;

class MedicationReminderProcessingTests {
    @Test void enqueuesDueOccurrencesThroughF16PortAndHonorsLimit() {
        var repo = new FakeRepository();
        var notifications = new FakeNotifications();
        var use = new ProcessMedicationReminders(repo, notifications);
        assertThat(use.process(100, 1)).isEqualTo(1);
        assertThat(notifications.values).hasSize(1);
        assertThat(use.process(100, 1)).isEqualTo(1);
        assertThat(notifications.values).hasSize(2);
        assertThat(notifications.values.get(0).dedupKey()).isEqualTo("medication-reminder:9:90");
    }

    private static final class FakeRepository implements MedicationReminderRepository {
        public MedicationReminderPage list(long p, int page, int size) { return new MedicationReminderPage(List.of(), page, size, 0); }
        public MedicationReminderPlan find(long p, long id) { return null; }
        public MedicationReminderPlan create(long p, MedicationReminderPlanDraft d) { return null; }
        public MedicationReminderPlan update(long p, long id, MedicationReminderPlanDraft d, String status) { return null; }
        public MedicationReminderPlan stop(long p, long id) { return null; }
        public boolean hasIntakes(long p, long id) { return false; }
        public MedicationIntake recordIntake(long p, long id, long s, String status, long now) { return null; }
        public MedicationIntakePage listIntakes(long p, long id, int page, int size) { return new MedicationIntakePage(List.of(), page, size, 0); }
        public List<MedicationReminderCandidate> dueCandidates(long now, int limit) { return List.of(new MedicationReminderCandidate(9, 7, 90, "Medicine", "1 tablet", "medication-reminder:9:90")); }
        public List<String> pendingNotificationKeys(long p, long id) { return List.of(); }
    }

    private static final class FakeNotifications implements MedicationReminderNotificationPort {
        List<MedicationReminderNotificationIntent> values = new ArrayList<>();
        public Optional<Long> enqueue(MedicationReminderNotificationIntent intent) { values.add(intent); return Optional.of((long) values.size()); }
        public void cancelPending(String key, long now) {}
    }
}
