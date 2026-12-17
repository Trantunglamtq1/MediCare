package com.medicare.notifications.application.usecase;

import com.medicare.notifications.application.port.out.NotificationProvider;
import com.medicare.notifications.application.port.out.NotificationRepository;

public final class DeliverNotifications {
    private static final int MAX_ATTEMPTS = 3;
    private final NotificationRepository repository;
    private final NotificationProvider provider;

    public DeliverNotifications(NotificationRepository repository, NotificationProvider provider) {
        this.repository = repository;
        this.provider = provider;
    }

    public int deliver(long now, int limit) {
        if (now <= 0 || limit < 1 || limit > 100) throw new IllegalArgumentException("INVALID_INPUT");
        int processed = 0;
        for (var notification : repository.due(now, limit)) {
            try {
                var receipt = provider.send(notification);
                if (receipt == null || receipt.reference() == null || receipt.reference().isBlank()) {
                    throw new IllegalStateException("provider acceptance missing");
                }
                repository.markSent(notification.id(), receipt.reference(), now);
            } catch (RuntimeException failure) {
                int nextAttempt = notification.attempts() + 1;
                long retryAt = nextAttempt >= MAX_ATTEMPTS ? now : now + (60L * (1L << Math.min(nextAttempt, 5)));
                repository.markFailed(notification.id(), safeMessage(failure), retryAt, now);
            }
            processed++;
        }
        return processed;
    }

    private static String safeMessage(RuntimeException failure) {
        String value = failure.getMessage() == null ? "provider failure" : failure.getMessage().replaceAll("[\\r\\n]", " ");
        return value.length() > 200 ? value.substring(0, 200) : value;
    }
}
