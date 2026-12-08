package com.medicare.medicationreminders;

import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.application.port.out.*;
import com.medicare.medicationreminders.application.usecase.ManageMedicationReminders;
import com.medicare.medicationreminders.domain.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class MedicationReminderUseCaseTests {
    private static final MedicationReminderActor PATIENT = new MedicationReminderActor(7, Set.of("patient"));
    private static final MedicationReminderTime EIGHT = new MedicationReminderTime(1L, "08:00", 127);

    @Test void patientScopeAndHistoryPreventUnsafeScheduleChanges() {
        var repository = new FakeRepository(plan("active"));
        var notifications = new FakeNotifications();
        var use = new ManageMedicationReminders(repository, notifications, new MedicationReminderPlanFactory());
        var patch = new MedicationReminderPatch(LocalDate.of(2026, 12, 9), null, null, null, null);
        assertThatThrownBy(() -> use.patch(PATIENT, 9, patch)).hasMessage("CONFLICT");
        assertThatThrownBy(() -> use.list(new MedicationReminderActor(7, Set.of("doctor")), 0, 20))
                .hasMessage("FORBIDDEN");
    }

    @Test void stopCancelsPendingKeysAndKeepsPlanTerminal() {
        var repository = new FakeRepository(plan("active"));
        var notifications = new FakeNotifications();
        var result = new ManageMedicationReminders(repository, notifications, new MedicationReminderPlanFactory()).stop(PATIENT, 9);
        assertThat(result.status()).isEqualTo("completed");
        assertThat(notifications.cancelled).containsExactly("medication-reminder:9:100");
    }

    private static MedicationReminderPlan plan(String status) {
        return new MedicationReminderPlan(9, 7, 10, null, "MED-10", "Medicine", "1 tablet",
                LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 20), "UTC", status, List.of(EIGHT));
    }

    private static final class FakeRepository implements MedicationReminderRepository {
        MedicationReminderPlan value;
        FakeRepository(MedicationReminderPlan value) { this.value = value; }
        public MedicationReminderPage list(long p, int page, int size) { return new MedicationReminderPage(List.of(value), page, size, 1); }
        public MedicationReminderPlan find(long p, long id) { if (p != 7 || id != 9) throw new MedicationReminderFailure("NOT_FOUND"); return value; }
        public MedicationReminderPlan create(long p, MedicationReminderPlanDraft d) { return value; }
        public MedicationReminderPlan update(long p, long id, MedicationReminderPlanDraft d, String status) { return value; }
        public MedicationReminderPlan stop(long p, long id) { value = new MedicationReminderPlan(value.id(), value.patientId(), value.medicationId(), value.prescriptionItemId(), value.medicationCode(), value.medicationName(), value.doseText(), value.startsOn(), value.endsOn(), value.timezone(), "completed", value.times()); return value; }
        public boolean hasIntakes(long p, long id) { return true; }
        public MedicationIntake recordIntake(long p, long id, long s, String status, long now) { return null; }
        public MedicationIntakePage listIntakes(long p, long id, int page, int size) { return new MedicationIntakePage(List.of(), page, size, 0); }
        public List<MedicationReminderCandidate> dueCandidates(long now, int limit) { return List.of(); }
        public List<String> pendingNotificationKeys(long p, long id) { return List.of("medication-reminder:9:100"); }
    }

    private static final class FakeNotifications implements MedicationReminderNotificationPort {
        List<String> cancelled = new ArrayList<>();
        public Optional<Long> enqueue(MedicationReminderNotificationIntent intent) { return Optional.empty(); }
        public void cancelPending(String key, long now) { cancelled.add(key); }
    }
}
