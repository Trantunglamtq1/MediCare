package com.medicare.reminders.application.usecase;

import com.medicare.reminders.application.model.ReminderPage;
import com.medicare.reminders.application.port.out.*;
import com.medicare.reminders.domain.*;

public final class ListAppointmentReminders {
    private final AppointmentReminderRepository repository;
    private final ReminderNotificationPort notifications;

    public ListAppointmentReminders(AppointmentReminderRepository repository, ReminderNotificationPort notifications) {
        this.repository = repository;
        this.notifications = notifications;
    }

    public ReminderPage list(ReminderActor actor, int page, int size, long now) {
        ReminderRules.patient(actor);
        ReminderRules.page(page, size);
        var reconciliation = repository.reconcile(actor.id(), now);
        reconciliation.cancelledKeys().forEach(key -> notifications.cancelPending(key, now));
        return repository.list(actor.id(), page, size);
    }
}
