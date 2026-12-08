package com.medicare.healthmetrics.application.model;

import java.util.List;

public record HealthMetricPage(List<HealthMetric> items, int page, int size, long total) {}
