package com.medicare.notifications.application.model;

public record PendingNotification(long id, long userId, String channel, String title, String body, int attempts) {}
