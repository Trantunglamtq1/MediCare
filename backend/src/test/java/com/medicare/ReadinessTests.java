package com.medicare;

import com.medicare.foundation.application.usecase.CheckReadiness;
import com.medicare.foundation.adapter.in.health.ReadinessHealthIndicator;
import com.medicare.foundation.adapter.out.persistence.SQLiteDatabaseProbe;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Status;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import static org.assertj.core.api.Assertions.*;

class ReadinessTests {
    @Test void readinessDelegatesToPortWithoutFramework() {
        assertThat(new CheckReadiness(() -> true).isReady()).isTrue();
        assertThat(new CheckReadiness(() -> false).isReady()).isFalse();
        assertThatNullPointerException().isThrownBy(() -> new CheckReadiness(null));
    }

    @Test void healthAdapterExposesNoDetailsOnEitherOutcome() {
        for (boolean ready : new boolean[]{true, false}) {
            var health = new ReadinessHealthIndicator(new CheckReadiness(() -> ready)).health();
            assertThat(health.getStatus()).isEqualTo(ready ? Status.UP : Status.DOWN);
            assertThat(health.getDetails()).isEmpty();
        }
    }

    @Test void realProbeRequiresForeignKeyEnforcement() {
        for (boolean enforce : new boolean[]{true, false}) {
            var config = new SQLiteConfig();
            config.enforceForeignKeys(enforce);
            var source = new SQLiteDataSource(config);
            source.setUrl("jdbc:sqlite::memory:");
            assertThat(new SQLiteDatabaseProbe(source).isAvailable()).isEqualTo(enforce);
        }
    }

    @Test void databaseConnectionFailureReturnsUnavailable() {
        var source = new SQLiteDataSource();
        source.setUrl("jdbc:sqlite:/nonexistent-parent-for-medicare-test/db.sqlite");
        assertThat(new SQLiteDatabaseProbe(source).isAvailable()).isFalse();
    }
}
