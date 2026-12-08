package com.medicare.healthmetrics.application.usecase;

import com.medicare.healthmetrics.application.model.HealthMetric;
import com.medicare.healthmetrics.application.port.out.HealthMetricRepository;
import com.medicare.healthmetrics.domain.*;

import java.math.BigDecimal;

public final class UpdateHealthMetric {
    private final HealthMetricRepository repository;
    private final HealthMetricFactory factory;

    public UpdateHealthMetric(HealthMetricRepository repository, HealthMetricFactory factory) {
        this.repository = repository; this.factory = factory;
    }

    public HealthMetric update(HealthMetricActor actor, long id, long version, String type, BigDecimal primary,
                               BigDecimal secondary, String unit, long measuredAt, String note, long now) {
        HealthMetricRules.patient(actor); HealthMetricRules.version(version);
        if (id <= 0 || measuredAt > now || now <= 0) throw new HealthMetricFailure("INVALID_INPUT");
        return repository.update(actor.id(), id, version, factory.create(type, primary, secondary, unit, measuredAt, note), now);
    }

    public HealthMetric hide(HealthMetricActor actor, long id, long now) {
        HealthMetricRules.patient(actor);
        if (id <= 0 || now <= 0) throw new HealthMetricFailure("INVALID_INPUT");
        return repository.hide(actor.id(), id, now);
    }
}
