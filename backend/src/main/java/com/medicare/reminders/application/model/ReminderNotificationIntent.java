package com.medicare.reminders.application.model;

public record ReminderNotificationIntent(long userId, String title, String body,
                                         String dedupKey, long scheduledAt, long createdAt) {}
