package com.medicare.bootstrap;

import com.medicare.notifications.application.port.out.*;
import com.medicare.notifications.application.usecase.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class NotificationConfiguration {
    @Bean ManageNotificationPreferences manageNotificationPreferences(NotificationPreferencesRepository preferences, NotificationDeviceRepository devices) {
        return new ManageNotificationPreferences(preferences, devices);
    }

    @Bean ManageNotificationDevices manageNotificationDevices(NotificationDeviceRepository devices) {
        return new ManageNotificationDevices(devices);
    }

    @Bean ReadNotifications readNotifications(NotificationRepository notifications) {
        return new ReadNotifications(notifications);
    }

    @Bean DeliverNotifications deliverNotifications(NotificationRepository notifications, NotificationProvider provider) {
        return new DeliverNotifications(notifications, provider);
    }
}
