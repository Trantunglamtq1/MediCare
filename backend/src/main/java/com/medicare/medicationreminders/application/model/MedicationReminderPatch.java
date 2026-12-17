package com.medicare.medicationreminders.application.model;

import com.medicare.medicationreminders.domain.MedicationReminderTime;
import java.time.LocalDate;
import java.util.List;

public record MedicationReminderPatch(LocalDate startsOn, LocalDate endsOn, String timezone,
                                      List<MedicationReminderTime> times, String status) {}
