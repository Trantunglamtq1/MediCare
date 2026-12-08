package com.medicare.notifications.application.usecase;

import com.medicare.notifications.application.model.Notification;
import com.medicare.notifications.application.model.NotificationPage;
import com.medicare.notifications.application.port.out.NotificationRepository;
import com.medicare.notifications.domain.NotificationActor;
import com.medicare.notifications.domain.NotificationFailure;

public final class ReadNotifications {
    private final NotificationRepository repository;

    public ReadNotifications(NotificationRepository repository) {
        this.repository = repository;
    }

    public NotificationPage list(NotificationActor actor, int page, int size) {
        requirePatient(actor);
        validatePage(page, size);
        return repository.list(actor.id(), page, size);
    }

    public Notification markRead(NotificationActor actor, long id, long now) {
        requirePatient(actor);
        if (id <= 0 || now <= 0) throw new NotificationFailure("INVALID_INPUT");
        return repository.markRead(actor.id(), id, now).orElseThrow(() -> new NotificationFailure("NOT_FOUND"));
    }

    private static void validatePage(int page, int size) {
        if (page < 0 || page > 1_000_000 || size < 1 || size > 100) throw new NotificationFailure("INVALID_INPUT");
    }

    private static void requirePatient(NotificationActor actor) {
        if (actor == null || !actor.valid()) throw new NotificationFailure("FORBIDDEN");
    }
}
