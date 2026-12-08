package com.medicare.notifications.application.model;

import java.util.List;

public record NotificationPage(List<Notification> items, int page, int size, long total) {
    public NotificationPage {
        items = List.copyOf(items);
    }
}
