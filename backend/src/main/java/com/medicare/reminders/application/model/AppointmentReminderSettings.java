package com.medicare.reminders.application.model;

public record AppointmentReminderSettings(long userId, boolean enabled, String timezone,
                                          int leadMinutes, long updatedAt) {}
