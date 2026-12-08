package com.medicare.healthmetrics.domain;

import java.math.BigDecimal;

public record HealthMetricMeasurement(String metricType, BigDecimal valuePrimary,
                                      BigDecimal valueSecondary, String unit,
                                      long measuredAt, String note) {}
