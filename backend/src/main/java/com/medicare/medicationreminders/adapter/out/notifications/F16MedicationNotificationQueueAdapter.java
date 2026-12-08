package com.medicare.medicationreminders.adapter.out.notifications;

import com.medicare.medicationreminders.application.model.MedicationReminderNotificationIntent;
import com.medicare.medicationreminders.application.port.out.MedicationReminderNotificationPort;
import com.medicare.notifications.application.model.NotificationIntent;
import com.medicare.notifications.application.port.out.NotificationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class F16MedicationNotificationQueueAdapter implements MedicationReminderNotificationPort {
    private final NotificationRepository notifications;

    public F16MedicationNotificationQueueAdapter(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Override
    @Transactional
    public Optional<Long> enqueue(MedicationReminderNotificationIntent intent) {
        return notifications.enqueue(new NotificationIntent(intent.userId(), "medication_reminder", "in_app",
                intent.title(), intent.body(), intent.dedupKey(), intent.scheduledAt(), intent.createdAt())).map(value -> value.id());
    }

    @Override
    public void cancelPending(String dedupKey, long now) { notifications.cancelPending(dedupKey, now); }
}
