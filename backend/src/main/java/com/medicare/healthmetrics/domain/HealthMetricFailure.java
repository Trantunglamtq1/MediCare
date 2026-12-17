package com.medicare.healthmetrics.domain;

public final class HealthMetricFailure extends RuntimeException {
    public HealthMetricFailure(String code) { super(code); }
}
