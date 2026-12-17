package com.medicare.patients.domain;
import java.time.LocalDate;
import java.time.Clock;
import java.time.DateTimeException;
import java.util.Set;

public final class OwnProfileRules {
    private OwnProfileRules() {}
    public static void actor(OwnProfileActor actor) {
        if (actor == null || !actor.isPatientOnly()) throw new OwnProfileFailure("FORBIDDEN");
    }
    public static String name(String value) {
        if (value == null) throw new OwnProfileFailure("INVALID_INPUT");
        String result = value.trim();
        if (result.isEmpty() || result.length() > 120 || controls(result)) throw new OwnProfileFailure("INVALID_INPUT");
        return result;
    }
    public static String optional(String value, int max) {
        if (value == null) return null;
        String result = value.trim();
        if (result.length() > max || controls(result)) throw new OwnProfileFailure("INVALID_INPUT");
        return result.isEmpty() ? null : result;
    }
    public static String sex(String value) {
        if (value == null || !Set.of("male", "female", "other", "unknown").contains(value)) throw new OwnProfileFailure("INVALID_INPUT");
        return value;
    }
    public static String birthDate(String value, Clock clock) {
        if (value == null) return null;
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new OwnProfileFailure("INVALID_INPUT");
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.isAfter(LocalDate.now(clock))) throw new OwnProfileFailure("INVALID_INPUT");
            return date.toString();
        } catch (DateTimeException failure) { throw new OwnProfileFailure("INVALID_INPUT"); }
    }
    private static boolean controls(String value) { return value.codePoints().anyMatch(Character::isISOControl); }
}
