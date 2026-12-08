package com.medicare.notifications.application.port.out;

import com.medicare.notifications.application.model.*;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository {
    NotificationPage list(long userId, int page, int size);
    Optional<Notification> find(long userId, long id);
    Optional<Notification> markRead(long userId, long id, long now);
    Optional<Notification> enqueue(NotificationIntent intent);
    List<PendingNotification> due(long now, int limit);
    void markSent(long id, String providerReference, long now);
    void markFailed(long id, String error, long nextAttemptAt, long now);
    void cancelPending(String dedupKey, long now);
}
