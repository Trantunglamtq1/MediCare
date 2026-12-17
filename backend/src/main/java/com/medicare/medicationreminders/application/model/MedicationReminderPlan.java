package com.medicare.medicationreminders.application.model;

import com.medicare.medicationreminders.domain.MedicationReminderTime;
import java.time.LocalDate;
import java.util.List;

public record MedicationReminderPlan(long id, long patientId, long medicationId, Long prescriptionItemId,
                                     String medicationCode, String medicationName, String doseText,
                                     LocalDate startsOn, LocalDate endsOn, String timezone, String status,
                                     List<MedicationReminderTime> times) {}
