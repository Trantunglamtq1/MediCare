package com.medicare.medicationreminders.domain;

import java.time.LocalDate;
import java.util.List;

public final class MedicationReminderPlanFactory {
    public MedicationReminderPlanDraft create(long medicationId, Long prescriptionItemId, String doseText,
                                               LocalDate startsOn, LocalDate endsOn, String timezone,
                                               List<MedicationReminderTime> times) {
        MedicationReminderRules.medication(medicationId, doseText, prescriptionItemId);
        MedicationReminderRules.schedule(startsOn, endsOn, timezone, times);
        return new MedicationReminderPlanDraft(medicationId, prescriptionItemId,
                doseText == null ? null : doseText.trim(), startsOn, endsOn, timezone.trim(), List.copyOf(times));
    }
}
