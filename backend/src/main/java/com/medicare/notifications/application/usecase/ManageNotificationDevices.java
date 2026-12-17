package com.medicare.notifications.application.usecase;

import com.medicare.notifications.application.model.NotificationDevice;
import com.medicare.notifications.application.port.out.NotificationDeviceRepository;
import com.medicare.notifications.domain.NotificationActor;
import com.medicare.notifications.domain.NotificationFailure;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class ManageNotificationDevices {
    private final NotificationDeviceRepository repository;

    public ManageNotificationDevices(NotificationDeviceRepository repository) {
        this.repository = repository;
    }

    public NotificationDevice register(NotificationActor actor, String platform, String token, long now) {
        requirePatient(actor);
        if (now <= 0 || platform == null || !java.util.Set.of("android", "ios", "web").contains(platform)
                || token == null || token.trim().length() < 8 || token.trim().length() > 4096) {
            throw new NotificationFailure("INVALID_INPUT");
        }
        return repository.register(actor.id(), platform, digest(token.trim()), now);
    }

    public void revoke(NotificationActor actor, long id, long now) {
        requirePatient(actor);
        if (id <= 0 || now <= 0 || !repository.revoke(actor.id(), id, now)) {
            throw new NotificationFailure("NOT_FOUND");
        }
    }

    private static String digest(String token) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(64);
            for (byte value : bytes) result.append(String.format("%02x", value));
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static void requirePatient(NotificationActor actor) {
        if (actor == null || !actor.valid()) throw new NotificationFailure("FORBIDDEN");
    }
}
