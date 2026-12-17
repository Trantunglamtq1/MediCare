package com.medicare.healthmetrics.application.usecase;

import com.medicare.healthmetrics.application.model.*;
import com.medicare.healthmetrics.application.port.out.HealthMetricRepository;
import com.medicare.healthmetrics.domain.*;

public final class ReadHealthMetrics {
    private final HealthMetricRepository repository;
    public ReadHealthMetrics(HealthMetricRepository repository) { this.repository = repository; }

    public HealthMetricPage list(HealthMetricActor actor, HealthMetricFilter filter, int page, int size) {
        HealthMetricRules.patient(actor); HealthMetricRules.page(page, size);
        var safe = filter == null ? new HealthMetricFilter(null, null, null) : filter;
        HealthMetricRules.filters(safe.metricType(), safe.from(), safe.to());
        return repository.list(actor.id(), safe, page, size);
    }

    public HealthMetric get(HealthMetricActor actor, long id) {
        HealthMetricRules.patient(actor);
        if (id <= 0) throw new HealthMetricFailure("INVALID_INPUT");
        return repository.find(actor.id(), id).orElseThrow(() -> new HealthMetricFailure("NOT_FOUND"));
    }
}
