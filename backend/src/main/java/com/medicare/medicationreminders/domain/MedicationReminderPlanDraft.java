package com.medicare.medicationreminders.domain;

import java.time.LocalDate;
import java.util.List;

public record MedicationReminderPlanDraft(long medicationId, Long prescriptionItemId, String doseText,
                                          LocalDate startsOn, LocalDate endsOn, String timezone,
                                          List<MedicationReminderTime> times) {}
