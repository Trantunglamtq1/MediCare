package com.medicare.notifications.application.usecase;

import com.medicare.notifications.application.model.NotificationPreferences;
import com.medicare.notifications.application.port.out.NotificationDeviceRepository;
import com.medicare.notifications.application.port.out.NotificationPreferencesRepository;
import com.medicare.notifications.domain.NotificationActor;
import com.medicare.notifications.domain.NotificationFailure;

public final class ManageNotificationPreferences {
    private final NotificationPreferencesRepository repository;
    private final NotificationDeviceRepository devices;

    public ManageNotificationPreferences(NotificationPreferencesRepository repository, NotificationDeviceRepository devices) {
        this.repository = repository;
        this.devices = devices;
    }

    public NotificationPreferences get(NotificationActor actor, long now) {
        requirePatient(actor);
        if (now <= 0) throw new NotificationFailure("INVALID_INPUT");
        return repository.find(actor.id()).orElseGet(() -> defaults(actor.id(), now));
    }

    public NotificationPreferences update(NotificationActor actor, NotificationPreferences requested, long now) {
        requirePatient(actor);
        if (requested == null || now <= 0 || requested.userId() != actor.id()) {
            throw new NotificationFailure("INVALID_INPUT");
        }
        if (requested.emailEnabled() || requested.smsEnabled()) {
            throw new NotificationFailure("CHANNEL_UNAVAILABLE");
        }
        if (requested.pushEnabled() && !devices.hasActive(actor.id())) {
            throw new NotificationFailure("DEVICE_REQUIRED");
        }
        return repository.save(new NotificationPreferences(actor.id(), requested.inAppEnabled(), requested.pushEnabled(),
                false, false, now));
    }

    private static NotificationPreferences defaults(long userId, long now) {
        return new NotificationPreferences(userId, true, false, false, false, now);
    }

    private static void requirePatient(NotificationActor actor) {
        if (actor == null || !actor.valid()) throw new NotificationFailure("FORBIDDEN");
    }
}
