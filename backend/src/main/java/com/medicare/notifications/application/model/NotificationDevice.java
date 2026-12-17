package com.medicare.notifications.application.model;

public record NotificationDevice(long id, String platform, boolean active, long createdAt, long lastSeenAt) {}
