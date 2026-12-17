package com.medicare.notifications.application.port.out;

import com.medicare.notifications.application.model.PendingNotification;
import com.medicare.notifications.application.model.ProviderReceipt;

public interface NotificationProvider {
    ProviderReceipt send(PendingNotification notification);
}
