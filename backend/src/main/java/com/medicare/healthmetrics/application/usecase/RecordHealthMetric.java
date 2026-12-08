package com.medicare.healthmetrics.application.usecase;

import com.medicare.healthmetrics.application.model.HealthMetric;
import com.medicare.healthmetrics.application.port.out.HealthMetricRepository;
import com.medicare.healthmetrics.domain.*;

import java.math.BigDecimal;

public final class RecordHealthMetric {
    private final HealthMetricRepository repository;
    private final HealthMetricFactory factory;

    public RecordHealthMetric(HealthMetricRepository repository, HealthMetricFactory factory) {
        this.repository = repository; this.factory = factory;
    }

    public HealthMetric execute(HealthMetricActor actor, String type, BigDecimal primary, BigDecimal secondary,
                                String unit, long measuredAt, String note, long now) {
        HealthMetricRules.patient(actor);
        if (measuredAt > now || now <= 0) throw new HealthMetricFailure("INVALID_INPUT");
        return repository.create(actor.id(), factory.create(type, primary, secondary, unit, measuredAt, note), now);
    }
}
