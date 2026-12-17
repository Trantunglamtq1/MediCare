package com.medicare.notifications.application.model;

public record NotificationPreferences(long userId, boolean inAppEnabled, boolean pushEnabled,
                                      boolean emailEnabled, boolean smsEnabled, long updatedAt) {}
