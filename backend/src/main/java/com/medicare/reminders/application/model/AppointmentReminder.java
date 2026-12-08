package com.medicare.reminders.application.model;

public record AppointmentReminder(long id, long userId, String sourceType, long sourceId,
                                  long sourceStartsAt, long reminderAt, String timezone,
                                  int leadMinutes, String status, Long notificationId,
                                  long createdAt, long updatedAt) {}
