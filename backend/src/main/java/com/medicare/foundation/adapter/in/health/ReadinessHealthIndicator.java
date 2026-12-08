package com.medicare.foundation.adapter.in.health;

import com.medicare.foundation.application.usecase.CheckReadiness;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;

public final class ReadinessHealthIndicator implements HealthIndicator {
    private final CheckReadiness readiness;

    public ReadinessHealthIndicator(CheckReadiness readiness) {
        this.readiness = readiness;
    }

    @Override
    public Health health() {
        return readiness.isReady() ? Health.up().build() : Health.down().build();
    }
}
