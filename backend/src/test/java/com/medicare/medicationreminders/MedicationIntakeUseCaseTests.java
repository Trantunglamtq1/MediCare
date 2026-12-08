package com.medicare.medicationreminders;

import com.medicare.medicationreminders.application.model.*;
import com.medicare.medicationreminders.application.port.out.*;
import com.medicare.medicationreminders.application.usecase.ManageMedicationIntakes;
import com.medicare.medicationreminders.domain.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class MedicationIntakeUseCaseTests {
    @Test void rejectsFutureAndMismatchedOccurrencesAndAllowsSameStatusReplay() {
        var plan = new MedicationReminderPlan(9, 7, 10, null, "MED-10", "Medicine", "1 tablet",
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), "UTC", "active",
                List.of(new MedicationReminderTime(1L, "08:00", 127)));
        var repository = new FakeRepository(plan);
        var use = new ManageMedicationIntakes(repository);
        long scheduled = LocalDate.of(2026, 12, 8).atTime(8, 0).toEpochSecond(java.time.ZoneOffset.UTC);
        assertThatThrownBy(() -> use.record(new MedicationReminderActor(7, Set.of("patient")), 9, scheduled + 3600, "taken", scheduled))
                .hasMessage("INVALID_INPUT");
        var first = use.record(new MedicationReminderActor(7, Set.of("patient")), 9, scheduled, "taken", scheduled + 60);
        assertThat(first.status()).isEqualTo("taken");
        assertThat(use.record(new MedicationReminderActor(7, Set.of("patient")), 9, scheduled, "taken", scheduled + 120))
                .isSameAs(first);
        assertThatThrownBy(() -> use.record(new MedicationReminderActor(7, Set.of("patient")), 9, scheduled, "skipped", scheduled + 120))
                .hasMessage("CONFLICT");
    }

    private static final class FakeRepository implements MedicationReminderRepository {
        final MedicationReminderPlan plan;
        MedicationIntake intake;
        FakeRepository(MedicationReminderPlan plan) { this.plan = plan; }
        public MedicationReminderPage list(long p, int page, int size) { return new MedicationReminderPage(List.of(), page, size, 0); }
        public MedicationReminderPlan find(long p, long id) { return plan; }
        public MedicationReminderPlan create(long p, MedicationReminderPlanDraft d) { return plan; }
        public MedicationReminderPlan update(long p, long id, MedicationReminderPlanDraft d, String status) { return plan; }
        public MedicationReminderPlan stop(long p, long id) { return plan; }
        public boolean hasIntakes(long p, long id) { return intake != null; }
        public MedicationIntake recordIntake(long p, long id, long s, String status, long now) {
            if (intake != null) { if (!intake.status().equals(status)) throw new MedicationReminderFailure("CONFLICT"); return intake; }
            return intake = new MedicationIntake(1, id, s, status, "taken".equals(status) ? now : null, plan.doseText(), p, now);
        }
        public MedicationIntakePage listIntakes(long p, long id, int page, int size) { return new MedicationIntakePage(List.of(), page, size, 0); }
        public List<MedicationReminderCandidate> dueCandidates(long now, int limit) { return List.of(); }
        public List<String> pendingNotificationKeys(long p, long id) { return List.of(); }
    }
}
