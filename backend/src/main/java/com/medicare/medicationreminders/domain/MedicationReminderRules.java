package com.medicare.medicationreminders.domain;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class MedicationReminderRules {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private MedicationReminderRules() {}

    public static void patient(MedicationReminderActor actor) {
        if (actor == null || !actor.valid()) throw new MedicationReminderFailure("FORBIDDEN");
    }

    public static void page(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new MedicationReminderFailure("INVALID_INPUT");
    }

    public static LocalDate date(String value) {
        if (value == null || value.isBlank()) throw new MedicationReminderFailure("INVALID_INPUT");
        try { return LocalDate.parse(value, DATE); }
        catch (DateTimeParseException ex) { throw new MedicationReminderFailure("INVALID_INPUT"); }
    }

    public static void schedule(LocalDate startsOn, LocalDate endsOn, String timezone,
                                List<MedicationReminderTime> times) {
        if (startsOn == null || (endsOn != null && endsOn.isBefore(startsOn))
                || timezone == null || timezone.isBlank() || times == null || times.isEmpty() || times.size() > 20) {
            throw new MedicationReminderFailure("INVALID_INPUT");
        }
        try { ZoneId.of(timezone.trim()); }
        catch (DateTimeException ex) { throw new MedicationReminderFailure("INVALID_INPUT"); }
        for (var time : times) {
            if (time == null || time.weekdaysMask() < 1 || time.weekdaysMask() > 127 || time.localTime() == null) {
                throw new MedicationReminderFailure("INVALID_INPUT");
            }
            try { LocalTime.parse(time.localTime(), TIME); }
            catch (DateTimeParseException ex) { throw new MedicationReminderFailure("INVALID_INPUT"); }
        }
    }

    public static void medication(long medicationId, String doseText, Long prescriptionItemId) {
        if (medicationId <= 0 || (prescriptionItemId == null && (doseText == null || doseText.isBlank()))) {
            throw new MedicationReminderFailure("INVALID_INPUT");
        }
    }

    public static void status(String status) {
        if (!"active".equals(status) && !"paused".equals(status)) {
            throw new MedicationReminderFailure("INVALID_INPUT");
        }
    }

    public static void intakeStatus(String status) {
        if (!"taken".equals(status) && !"skipped".equals(status)) {
            throw new MedicationReminderFailure("INVALID_INPUT");
        }
    }

    public static boolean matches(LocalDate startsOn, LocalDate endsOn, String timezone,
                                  java.util.List<MedicationReminderTime> times, long scheduledAt) {
        if (scheduledAt <= 0) return false;
        var local = Instant.ofEpochSecond(scheduledAt).atZone(ZoneId.of(timezone));
        var date = local.toLocalDate();
        if (date.isBefore(startsOn) || (endsOn != null && date.isAfter(endsOn))) return false;
        int bit = 1 << (local.getDayOfWeek().getValue() - 1);
        return times.stream().anyMatch(t -> t.weekdaysMask() == (t.weekdaysMask() | bit)
                && LocalTime.parse(t.localTime(), TIME).equals(local.toLocalTime().withSecond(0).withNano(0)));
    }
}
