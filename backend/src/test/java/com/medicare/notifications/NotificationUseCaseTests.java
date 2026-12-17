package com.medicare.notifications;

import com.medicare.notifications.application.model.*;
import com.medicare.notifications.application.port.out.*;
import com.medicare.notifications.application.usecase.*;
import com.medicare.notifications.domain.NotificationActor;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class NotificationUseCaseTests {
    private static final NotificationActor PATIENT = new NotificationActor(7, Set.of("patient"));

    @Test void defaultsAndChannelOwnershipRulesAreEnforced() {
        var preferences = new PreferencesFake();
        var devices = new DevicesFake();
        var use = new ManageNotificationPreferences(preferences, devices);
        assertThat(use.get(PATIENT, 100).inAppEnabled()).isTrue();
        assertThatThrownBy(() -> use.update(PATIENT, new NotificationPreferences(7, true, true, false, false, 0), 100))
                .hasMessage("DEVICE_REQUIRED");
        devices.active = true;
        assertThat(use.update(PATIENT, new NotificationPreferences(7, true, true, false, false, 0), 100).pushEnabled()).isTrue();
        assertThatThrownBy(() -> use.update(PATIENT, new NotificationPreferences(7, true, false, true, false, 0), 100))
                .hasMessage("CHANNEL_UNAVAILABLE");
        assertThatThrownBy(() -> use.get(new NotificationActor(7, Set.of("doctor")), 100)).hasMessage("FORBIDDEN");
    }

    @Test void deviceRegistrationHashesAndReadUseCaseValidatesOwnership() {
        var devices = new DevicesFake();
        var manage = new ManageNotificationDevices(devices);
        var first = manage.register(PATIENT, "android", "device-token-123", 100);
        assertThat(first.platform()).isEqualTo("android");
        assertThat(devices.digest).isNotEqualTo("device-token-123").hasSize(64);
        assertThatThrownBy(() -> manage.register(PATIENT, "xbox", "device-token-123", 100)).hasMessage("INVALID_INPUT");
        var notifications = new NotificationsFake();
        var read = new ReadNotifications(notifications);
        assertThat(read.list(PATIENT, 0, 20).total()).isZero();
        assertThat(read.markRead(PATIENT, 9, 100).readAt()).isEqualTo(100L);
        assertThatThrownBy(() -> read.list(new NotificationActor(7, Set.of("doctor")), 0, 20)).hasMessage("FORBIDDEN");
    }

    private static final class PreferencesFake implements NotificationPreferencesRepository {
        NotificationPreferences value;
        public Optional<NotificationPreferences> find(long user) { return Optional.ofNullable(value); }
        public NotificationPreferences save(NotificationPreferences x) { return value = x; }
    }
    private static final class DevicesFake implements NotificationDeviceRepository {
        boolean active; String digest;
        public NotificationDevice register(long user, String platform, String tokenDigest, long now) { digest = tokenDigest; active = true; return new NotificationDevice(1, platform, true, now, now); }
        public boolean hasActive(long user) { return active; }
        public boolean revoke(long user, long id, long now) { return true; }
    }
    private static final class NotificationsFake implements NotificationRepository {
        public NotificationPage list(long user, int page, int size) { return new NotificationPage(List.of(), page, size, 0); }
        public Optional<Notification> find(long user, long id) { return Optional.empty(); }
        public Optional<Notification> markRead(long user, long id, long now) { return Optional.of(new Notification(id, "k", "in_app", "t", "b", "sent", 0, 1, 2L, now, 1)); }
        public Optional<Notification> enqueue(NotificationIntent intent) { return Optional.empty(); }
        public List<PendingNotification> due(long now, int limit) { return List.of(); }
        public void markSent(long id, String reference, long now) {}
        public void markFailed(long id, String error, long nextAttemptAt, long now) {}
        public void cancelPending(String dedupKey, long now) {}
    }
}
