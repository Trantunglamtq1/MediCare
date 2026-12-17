package com.medicare.reminders.application.model;

public record ReminderCandidate(long id, long userId, String sourceType, long sourceId,
                                long sourceStartsAt, long reminderAt, String timezone,
                                int leadMinutes, String dedupKey, Long notificationId) {}
