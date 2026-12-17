package com.medicare.healthmetrics.domain;

import java.math.BigDecimal;

public final class HealthMetricFactory {
    public HealthMetricMeasurement create(String metricType, BigDecimal valuePrimary, BigDecimal valueSecondary,
                                          String unit, long measuredAt, String note) {
        return HealthMetricRules.measurement(metricType, valuePrimary, valueSecondary, unit, measuredAt, note);
    }
}
