package com.medicare.reminders.application.model;

import java.util.List;

public record ReminderPage(List<AppointmentReminder> items, int page, int size, long total) {
    public ReminderPage {
        items = List.copyOf(items);
    }
}
