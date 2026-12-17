package com.medicare.notifications.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.notifications.application.model.*;
import com.medicare.notifications.application.usecase.*;
import com.medicare.notifications.domain.NotificationActor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/me")
public class NotificationController {
    private final ManageNotificationPreferences preferences;
    private final ManageNotificationDevices devices;
    private final ReadNotifications notifications;

    public NotificationController(ManageNotificationPreferences preferences, ManageNotificationDevices devices, ReadNotifications notifications) {
        this.preferences = preferences;
        this.devices = devices;
        this.notifications = notifications;
    }

    public record PreferencesView(boolean inAppEnabled, boolean pushEnabled, boolean emailEnabled, boolean smsEnabled, long updatedAt) {
        static PreferencesView of(NotificationPreferences x) { return new PreferencesView(x.inAppEnabled(), x.pushEnabled(), x.emailEnabled(), x.smsEnabled(), x.updatedAt()); }
    }

    public record PreferencesRequest(boolean inAppEnabled, boolean pushEnabled, boolean emailEnabled, boolean smsEnabled) {}
    public record DeviceRequest(String platform, String token) {}
    public record DeviceView(long id, String platform, boolean active, long createdAt, long lastSeenAt) {
        static DeviceView of(NotificationDevice x) { return new DeviceView(x.id(), x.platform(), x.active(), x.createdAt(), x.lastSeenAt()); }
    }
    public record NotificationView(long id, String kind, String channel, String title, String body, String status,
                                   int attempts, long scheduledAt, Long sentAt, Long readAt, long createdAt) {
        static NotificationView of(Notification x) { return new NotificationView(x.id(), x.kind(), x.channel(), x.title(), x.body(), x.status(), x.attempts(), x.scheduledAt(), x.sentAt(), x.readAt(), x.createdAt()); }
    }
    public record NotificationPageView(List<NotificationView> items, int page, int size, long total) {
        static NotificationPageView of(NotificationPage x) { return new NotificationPageView(x.items().stream().map(NotificationView::of).toList(), x.page(), x.size(), x.total()); }
    }

    @GetMapping("/notification-preferences")
    public PreferencesView getPreferences(@AuthenticationPrincipal SessionIdentity identity) {
        return PreferencesView.of(preferences.get(actor(identity), now()));
    }

    @PatchMapping("/notification-preferences")
    public PreferencesView updatePreferences(@AuthenticationPrincipal SessionIdentity identity, @RequestBody PreferencesRequest request) {
        var a = actor(identity);
        return PreferencesView.of(preferences.update(a, new NotificationPreferences(a == null ? 0 : a.id(), request.inAppEnabled(), request.pushEnabled(), request.emailEnabled(), request.smsEnabled(), now()), now()));
    }

    @PostMapping("/devices")
    public DeviceView registerDevice(@AuthenticationPrincipal SessionIdentity identity, @RequestBody DeviceRequest request) {
        return DeviceView.of(devices.register(actor(identity), request.platform(), request.token(), now()));
    }

    @DeleteMapping("/devices/{id}")
    public ResponseEntity<Void> revokeDevice(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        devices.revoke(actor(identity), id, now());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/notifications")
    public NotificationPageView listNotifications(@AuthenticationPrincipal SessionIdentity identity,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return NotificationPageView.of(notifications.list(actor(identity), page, size));
    }

    @PatchMapping("/notifications/{id}/read")
    public NotificationView markRead(@AuthenticationPrincipal SessionIdentity identity, @PathVariable long id) {
        return NotificationView.of(notifications.markRead(actor(identity), id, now()));
    }

    private NotificationActor actor(SessionIdentity identity) { return identity == null ? null : new NotificationActor(identity.id(), identity.roles()); }
    private long now() { return System.currentTimeMillis() / 1000; }
}
