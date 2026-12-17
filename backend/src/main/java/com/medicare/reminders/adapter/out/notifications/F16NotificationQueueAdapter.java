package com.medicare.reminders.adapter.out.notifications;

import com.medicare.notifications.application.model.NotificationIntent;
import com.medicare.notifications.application.port.out.NotificationRepository;
import com.medicare.reminders.application.model.ReminderNotificationIntent;
import com.medicare.reminders.application.port.out.ReminderNotificationPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class F16NotificationQueueAdapter implements ReminderNotificationPort {
    private final NotificationRepository notifications;

    public F16NotificationQueueAdapter(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public Optional<Long> enqueue(ReminderNotificationIntent intent) {
        return notifications.enqueue(new NotificationIntent(intent.userId(), "appointment_reminder", "in_app",
                intent.title(), intent.body(), intent.dedupKey(), intent.scheduledAt(), intent.createdAt())).map(value -> value.id());
    }

    @Override
    public void cancelPending(String dedupKey, long now) {
        notifications.cancelPending(dedupKey, now);
    }
}
