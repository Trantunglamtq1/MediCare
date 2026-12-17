package com.medicare.healthmetrics;

import com.medicare.healthmetrics.application.model.HealthMetric;
import com.medicare.healthmetrics.application.model.HealthMetricFilter;
import com.medicare.healthmetrics.application.model.HealthMetricPage;
import com.medicare.healthmetrics.application.port.out.HealthMetricRepository;
import com.medicare.healthmetrics.application.usecase.UpdateHealthMetric;
import com.medicare.healthmetrics.domain.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class HealthMetricMutationUseCaseTests {
    @Test void requiresPatientAndCurrentVersionForCorrection() {
        var repository = new FakeRepository();
        var use = new UpdateHealthMetric(repository, new HealthMetricFactory());
        var actor = new HealthMetricActor(7, Set.of("patient"));
        var updated = use.update(actor, 1, 0, "weight", new BigDecimal("71"), null, "kg", 150, "corrected", 200);
        assertThat(updated.measurement().valuePrimary()).isEqualByComparingTo("71");
        assertThatThrownBy(() -> use.update(actor, 1, 0, "weight", new BigDecimal("72"), null, "kg", 150, null, 200))
                .hasMessage("CONFLICT");
    }

    @Test void hideIsPatientScoped() {
        var use = new UpdateHealthMetric(new FakeRepository(), new HealthMetricFactory());
        assertThatThrownBy(() -> use.hide(new HealthMetricActor(7, Set.of("doctor")), 1, 200)).hasMessage("FORBIDDEN");
    }

    private static final class FakeRepository implements HealthMetricRepository {
        private long version;
        private HealthMetric value = new HealthMetric(1, 7,
                new HealthMetricMeasurement("weight", new BigDecimal("70"), null, "kg", 150, null),
                0, true, 100, 100);
        public HealthMetric create(long p, HealthMetricMeasurement m, long now) { return value; }
        public HealthMetricPage list(long p, HealthMetricFilter f, int page, int size) { return new HealthMetricPage(List.of(value), page, size, 1); }
        public Optional<HealthMetric> find(long p, long id) { return Optional.of(value); }
        public HealthMetric update(long p, long id, long expected, HealthMetricMeasurement m, long now) {
            if (expected != version) throw new HealthMetricFailure("CONFLICT");
            version++;
            return value = new HealthMetric(1, 7, m, version, true, 100, now);
        }
        public HealthMetric hide(long p, long id, long now) { return value; }
    }
}
