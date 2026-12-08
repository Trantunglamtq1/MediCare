package com.medicare.notifications.adapter.out.provider;

import com.medicare.notifications.application.model.PendingNotification;
import com.medicare.notifications.application.model.ProviderReceipt;
import com.medicare.notifications.application.port.out.NotificationProvider;
import org.springframework.stereotype.Component;

@Component
public class UnavailableNotificationProvider implements NotificationProvider {
    @Override
    public ProviderReceipt send(PendingNotification notification) {
        throw new IllegalStateException("provider not configured");
    }
}
