package com.medicare.reminders.domain;

import java.time.DateTimeException;
import java.time.ZoneId;

public final class ReminderRules {
    private ReminderRules() {}

    public static void patient(ReminderActor actor) {
        if (actor == null || !actor.valid()) throw new ReminderFailure("FORBIDDEN");
    }

    public static void page(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ReminderFailure("INVALID_INPUT");
    }

    public static void settings(String timezone, int leadMinutes) {
        if (timezone == null || timezone.isBlank() || leadMinutes < 5 || leadMinutes > 10080) {
            throw new ReminderFailure("INVALID_INPUT");
        }
        try {
            ZoneId.of(timezone.trim());
        } catch (DateTimeException invalidZone) {
            throw new ReminderFailure("INVALID_INPUT");
        }
    }
}
