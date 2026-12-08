package com.medicare.notifications;

import com.medicare.notifications.application.model.*;
import com.medicare.notifications.application.port.out.*;
import com.medicare.notifications.application.usecase.DeliverNotifications;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class NotificationDeliveryTests {
    @Test void marksSentOnlyAfterProviderAcceptance() {
        var repository = new DeliveryRepository();
        var provider = new FakeNotificationProvider(false);
        var delivery = new DeliverNotifications(repository, provider);
        assertThat(delivery.deliver(100, 10)).isEqualTo(1);
        assertThat(repository.sent).isTrue();
        assertThat(repository.failed).isFalse();
    }

    @Test void persistsFailuresAndStopsAfterThreeAttempts() {
        var repository = new DeliveryRepository();
        repository.notification = new PendingNotification(1, 7, "push", "title", "body", 2);
        var delivery = new DeliverNotifications(repository, new FakeNotificationProvider(true));
        delivery.deliver(100, 10);
        assertThat(repository.failed).isTrue();
        assertThat(repository.lastError).contains("provider rejected");
        assertThat(repository.nextAttempt).isEqualTo(100L);
    }

    private static final class FakeNotificationProvider implements NotificationProvider {
        private final boolean fail;
        FakeNotificationProvider(boolean fail) { this.fail = fail; }
        public ProviderReceipt send(PendingNotification notification) { if (fail) throw new IllegalStateException("provider rejected"); return new ProviderReceipt("fake-1"); }
    }
    private static final class DeliveryRepository implements NotificationRepository {
        PendingNotification notification = new PendingNotification(1, 7, "in_app", "title", "body", 0);
        boolean sent; boolean failed; String lastError; long nextAttempt;
        public NotificationPage list(long user, int page, int size) { return new NotificationPage(List.of(), page, size, 0); }
        public Optional<Notification> find(long user, long id) { return Optional.empty(); }
        public Optional<Notification> markRead(long user, long id, long now) { return Optional.empty(); }
        public Optional<Notification> enqueue(NotificationIntent intent) { return Optional.empty(); }
        public List<PendingNotification> due(long now, int limit) { return List.of(notification); }
        public void markSent(long id, String reference, long now) { sent = true; }
        public void markFailed(long id, String error, long nextAttemptAt, long now) { failed = true; lastError = error; nextAttempt = nextAttemptAt; }
        public void cancelPending(String dedupKey, long now) {}
    }
}
