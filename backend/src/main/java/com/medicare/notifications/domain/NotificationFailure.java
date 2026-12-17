package com.medicare.notifications.domain;

public final class NotificationFailure extends RuntimeException {
    public NotificationFailure(String code) {
        super(code);
    }
}
