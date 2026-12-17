package com.medicare.reminders.application.port.out;

import com.medicare.reminders.application.model.ReminderNotificationIntent;
import java.util.Optional;

public interface ReminderNotificationPort {
    Optional<Long> enqueue(ReminderNotificationIntent intent);
    void cancelPending(String dedupKey, long now);
}
