package com.medicare.reminders.adapter.in.web;

import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.reminders.application.model.*;
import com.medicare.reminders.application.usecase.*;
import com.medicare.reminders.domain.ReminderActor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/me")
public class AppointmentReminderController {
    private final ManageAppointmentReminderSettings settings;
    private final ListAppointmentReminders reminders;

    public AppointmentReminderController(ManageAppointmentReminderSettings settings, ListAppointmentReminders reminders) {
        this.settings = settings;
        this.reminders = reminders;
    }

    public record SettingsView(boolean enabled, String timezone, int leadMinutes, long updatedAt) {
        static SettingsView of(AppointmentReminderSettings value) {
            return new SettingsView(value.enabled(), value.timezone(), value.leadMinutes(), value.updatedAt());
        }
    }

    public record SettingsRequest(boolean enabled, String timezone, int leadMinutes) {}

    public record ReminderView(long id, String sourceType, long sourceId, long sourceStartsAt, long reminderAt,
                               String timezone, int leadMinutes, String status, Long notificationId) {
        static ReminderView of(AppointmentReminder value) {
            return new ReminderView(value.id(), value.sourceType(), value.sourceId(), value.sourceStartsAt(),
                    value.reminderAt(), value.timezone(), value.leadMinutes(), value.status(), value.notificationId());
        }
    }

    public record ReminderPageView(List<ReminderView> items, int page, int size, long total) {
        static ReminderPageView of(ReminderPage value) {
            return new ReminderPageView(value.items().stream().map(ReminderView::of).toList(), value.page(), value.size(), value.total());
        }
    }

    @GetMapping("/reminder-settings/appointments")
    public SettingsView getSettings(@AuthenticationPrincipal SessionIdentity identity) {
        return SettingsView.of(settings.get(actor(identity)));
    }

    @PutMapping("/reminder-settings/appointments")
    public SettingsView updateSettings(@AuthenticationPrincipal SessionIdentity identity,
                                       @RequestBody SettingsRequest request) {
        return SettingsView.of(settings.update(actor(identity), request.enabled(), request.timezone(), request.leadMinutes(), now()));
    }

    @GetMapping("/appointment-reminders")
    public ReminderPageView list(@AuthenticationPrincipal SessionIdentity identity,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "20") int size) {
        return ReminderPageView.of(reminders.list(actor(identity), page, size, now()));
    }

    private ReminderActor actor(SessionIdentity identity) {
        return identity == null ? null : new ReminderActor(identity.id(), identity.roles());
    }

    private long now() { return System.currentTimeMillis() / 1000; }
}
