package com.medicare.medicationreminders.application.model;

public record MedicationReminderCandidate(long planId, long patientId, long scheduledAt,
                                          String medicationName, String doseText, String dedupKey) {}
