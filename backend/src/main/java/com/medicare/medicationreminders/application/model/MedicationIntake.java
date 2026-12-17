package com.medicare.medicationreminders.application.model;

public record MedicationIntake(long id, long planId, long scheduledAt, String status,
                               Long takenAt, String doseSnapshot, long recordedBy, long createdAt) {}
