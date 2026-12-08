package com.medicare.notifications.application.model;

public record Notification(long id, String kind, String channel, String title, String body, String status,
                           int attempts, long scheduledAt, Long sentAt, Long readAt, long createdAt) {}
