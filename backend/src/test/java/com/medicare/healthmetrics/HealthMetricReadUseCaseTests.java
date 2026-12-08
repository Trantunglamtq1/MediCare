package com.medicare.healthmetrics;

import com.medicare.healthmetrics.application.model.*;
import com.medicare.healthmetrics.application.port.out.HealthMetricRepository;
import com.medicare.healthmetrics.application.usecase.ReadHealthMetrics;
import com.medicare.healthmetrics.domain.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class HealthMetricReadUseCaseTests {
    @Test void readsOnlyPatientOwnedRowsAndValidatesFilters() {
        var repository = new FakeRepository();
        var use = new ReadHealthMetrics(repository);
        var actor = new HealthMetricActor(7, Set.of("patient"));
        assertThat(use.list(actor, new HealthMetricFilter("weight", 100L, 200L), 0, 20).total()).isEqualTo(1);
        assertThatThrownBy(() -> use.list(actor, new HealthMetricFilter("bad", null, null), 0, 20)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> use.get(new HealthMetricActor(7, Set.of("doctor")), 1)).hasMessage("FORBIDDEN");
    }

    private static final class FakeRepository implements HealthMetricRepository {
        private final HealthMetric value = new HealthMetric(1, 7,
                new HealthMetricMeasurement("weight", new BigDecimal("70"), null, "kg", 150, null),
                0, true, 100, 100);
        public HealthMetric create(long p, HealthMetricMeasurement m, long now) { return value; }
        public HealthMetricPage list(long p, HealthMetricFilter f, int page, int size) { return new HealthMetricPage(List.of(value), page, size, 1); }
        public Optional<HealthMetric> find(long p, long id) { return p == 7 && id == 1 ? Optional.of(value) : Optional.empty(); }
        public HealthMetric update(long p, long id, long v, HealthMetricMeasurement m, long now) { return value; }
        public HealthMetric hide(long p, long id, long now) { return value; }
    }
}
