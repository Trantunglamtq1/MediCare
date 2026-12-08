package com.medicare.medicationreminders.application.port.out;

import com.medicare.medicationreminders.application.model.MedicationReminderNotificationIntent;

import java.util.Optional;

public interface MedicationReminderNotificationPort {
    Optional<Long> enqueue(MedicationReminderNotificationIntent intent);
    void cancelPending(String dedupKey, long now);
}
