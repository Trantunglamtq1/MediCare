package com.medicare.healthmetrics.application.model;

public record HealthMetricFilter(String metricType, Long from, Long to) {}
