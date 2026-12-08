package com.medicare.notifications.application.port.out;

import com.medicare.notifications.application.model.NotificationPreferences;
import java.util.Optional;

public interface NotificationPreferencesRepository {
    Optional<NotificationPreferences> find(long userId);
    NotificationPreferences save(NotificationPreferences preferences);
}
