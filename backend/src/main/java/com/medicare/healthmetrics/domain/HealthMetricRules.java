package com.medicare.healthmetrics.domain;

import java.math.BigDecimal;

public final class HealthMetricRules {
    private HealthMetricRules() {}

    public static void patient(HealthMetricActor actor) {
        if (actor == null || !actor.valid()) throw new HealthMetricFailure("FORBIDDEN");
    }

    public static void page(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new HealthMetricFailure("INVALID_INPUT");
    }

    public static void filters(String metricType, Long from, Long to) {
        if (metricType != null && !type(metricType)) throw new HealthMetricFailure("INVALID_INPUT");
        if (from != null && from <= 0 || to != null && to <= 0 || from != null && to != null && from > to) {
            throw new HealthMetricFailure("INVALID_INPUT");
        }
    }

    public static HealthMetricMeasurement measurement(String metricType, BigDecimal primary,
                                                      BigDecimal secondary, String unit,
                                                      long measuredAt, String note) {
        if (metricType == null || primary == null || unit == null || measuredAt <= 0 || !type(metricType)) {
            throw new HealthMetricFailure("INVALID_INPUT");
        }
        String normalizedType = metricType.trim();
        String normalizedUnit = unit.trim();
        if (note != null && note.length() > 1000) throw new HealthMetricFailure("INVALID_INPUT");
        if (primary.signum() <= 0 || !unitMatches(normalizedType, normalizedUnit)) {
            throw new HealthMetricFailure("INVALID_INPUT");
        }
        if ("blood_pressure".equals(normalizedType)) {
            if (secondary == null || secondary.signum() <= 0 || primary.compareTo(secondary) <= 0
                    || outside(primary, "40", "300") || outside(secondary, "20", "200")) {
                throw new HealthMetricFailure("INVALID_INPUT");
            }
        } else if (secondary != null || outside(primary, bounds(normalizedType)[0], bounds(normalizedType)[1])) {
            throw new HealthMetricFailure("INVALID_INPUT");
        }
        return new HealthMetricMeasurement(normalizedType, primary, secondary, normalizedUnit,
                measuredAt, note == null || note.isBlank() ? null : note.trim());
    }

    public static void version(long version) {
        if (version < 0) throw new HealthMetricFailure("INVALID_INPUT");
    }

    private static boolean type(String value) {
        return value != null && switch (value.trim()) {
            case "weight", "height", "heart_rate", "blood_pressure", "blood_glucose" -> true;
            default -> false;
        };
    }

    private static boolean unitMatches(String type, String unit) {
        return switch (type) {
            case "weight" -> "kg".equals(unit);
            case "height" -> "cm".equals(unit);
            case "heart_rate" -> "bpm".equals(unit);
            case "blood_pressure" -> "mmHg".equals(unit);
            case "blood_glucose" -> "mmol/L".equals(unit);
            default -> false;
        };
    }

    private static String[] bounds(String type) {
        return switch (type) {
            case "weight" -> new String[]{"0.1", "500"};
            case "height" -> new String[]{"30", "250"};
            case "heart_rate" -> new String[]{"20", "300"};
            case "blood_glucose" -> new String[]{"0.1", "100"};
            default -> new String[]{"0", "0"};
        };
    }

    private static boolean outside(BigDecimal value, String min, String max) {
        return value.compareTo(new BigDecimal(min)) < 0 || value.compareTo(new BigDecimal(max)) > 0;
    }
}
