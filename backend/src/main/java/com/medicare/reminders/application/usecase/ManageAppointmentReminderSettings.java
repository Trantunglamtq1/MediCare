package com.medicare.reminders.application.usecase;

import com.medicare.reminders.application.model.AppointmentReminderSettings;
import com.medicare.reminders.application.port.out.*;
import com.medicare.reminders.domain.*;

public final class ManageAppointmentReminderSettings {
    private final AppointmentReminderRepository repository;
    private final ReminderNotificationPort notifications;

    public ManageAppointmentReminderSettings(AppointmentReminderRepository repository, ReminderNotificationPort notifications) {
        this.repository = repository;
        this.notifications = notifications;
    }

    public AppointmentReminderSettings get(ReminderActor actor) {
        ReminderRules.patient(actor);
        return repository.settings(actor.id());
    }

    public AppointmentReminderSettings update(ReminderActor actor, boolean enabled, String timezone,
                                              int leadMinutes, long now) {
        ReminderRules.patient(actor);
        ReminderRules.settings(timezone, leadMinutes);
        var result = repository.saveSettings(new AppointmentReminderSettings(actor.id(), enabled, timezone.trim(), leadMinutes, now));
        var reconciliation = repository.reconcile(actor.id(), now);
        reconciliation.cancelledKeys().forEach(key -> notifications.cancelPending(key, now));
        return result;
    }
}
