package com.medicare.medicationreminders.application.usecase;

import com.medicare.medicationreminders.application.model.MedicationReminderNotificationIntent;
import com.medicare.medicationreminders.application.port.out.*;

public final class ProcessMedicationReminders {
    private final MedicationReminderRepository repository;
    private final MedicationReminderNotificationPort notifications;

    public ProcessMedicationReminders(MedicationReminderRepository repository,
                                      MedicationReminderNotificationPort notifications) {
        this.repository = repository;
        this.notifications = notifications;
    }

    public int process(long now, int limit) {
        if (now <= 0 || limit < 1 || limit > 100) throw new IllegalArgumentException("INVALID_INPUT");
        int processed = 0;
        for (var candidate : repository.dueCandidates(now, limit)) {
            if (processed >= limit) break;
            var intent = new MedicationReminderNotificationIntent(candidate.patientId(),
                    "Medication reminder", "Time to take " + candidate.medicationName() + " (" + candidate.doseText() + ")",
                    candidate.dedupKey(), candidate.scheduledAt(), now);
            if (notifications.enqueue(intent).isPresent()) processed++;
        }
        return processed;
    }
}
