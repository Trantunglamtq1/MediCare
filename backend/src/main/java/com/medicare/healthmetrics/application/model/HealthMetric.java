package com.medicare.healthmetrics.application.model;

import com.medicare.healthmetrics.domain.HealthMetricMeasurement;

public record HealthMetric(long id, long patientId, HealthMetricMeasurement measurement,
                           long version, boolean visible, long createdAt, long updatedAt) {}
