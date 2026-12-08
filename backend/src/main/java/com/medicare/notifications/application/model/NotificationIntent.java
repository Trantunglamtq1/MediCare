package com.medicare.notifications.application.model;

public record NotificationIntent(long userId, String kind, String channel, String title, String body,
                                 String dedupKey, long scheduledAt, long createdAt) {}
