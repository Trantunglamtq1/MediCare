package com.medicare.healthmetrics.application.port.out;

import com.medicare.healthmetrics.application.model.*;
import com.medicare.healthmetrics.domain.HealthMetricMeasurement;

import java.util.Optional;

public interface HealthMetricRepository {
    HealthMetric create(long patientId, HealthMetricMeasurement measurement, long now);
    HealthMetricPage list(long patientId, HealthMetricFilter filter, int page, int size);
    Optional<HealthMetric> find(long patientId, long id);
    HealthMetric update(long patientId, long id, long version, HealthMetricMeasurement measurement, long now);
    HealthMetric hide(long patientId, long id, long now);
}
