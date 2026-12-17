package com.medicare.reminders.application.port.out;

import com.medicare.reminders.application.model.*;
import java.util.List;

public interface AppointmentReminderRepository {
    AppointmentReminderSettings settings(long userId);
    AppointmentReminderSettings saveSettings(AppointmentReminderSettings settings);
    List<Long> enabledUsers();
    ReminderReconciliation reconcile(long userId, long now);
    ReminderPage list(long userId, int page, int size);
    void markEnqueued(long reminderId, long notificationId, long now);
}
