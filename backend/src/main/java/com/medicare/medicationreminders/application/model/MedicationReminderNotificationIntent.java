package com.medicare.medicationreminders.application.model;

public record MedicationReminderNotificationIntent(long userId, String title, String body,
                                                   String dedupKey, long scheduledAt, long createdAt) {}
