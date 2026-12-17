package com.medicare.notifications.application.port.out;

import com.medicare.notifications.application.model.NotificationDevice;

public interface NotificationDeviceRepository {
    NotificationDevice register(long userId, String platform, String tokenDigest, long now);
    boolean hasActive(long userId);
    boolean revoke(long userId, long id, long now);
}
