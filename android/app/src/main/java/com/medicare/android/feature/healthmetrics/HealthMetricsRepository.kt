package com.medicare.android.feature.healthmetrics

interface HealthMetricsRepository {
    suspend fun list(): List<HealthMetricSummary>
}

class DemoHealthMetricsRepository : HealthMetricsRepository {
    override suspend fun list() = listOf(
        HealthMetricSummary(MetricType.WEIGHT, "68.4", measuredAt = "2 ngày trước"),
        HealthMetricSummary(MetricType.BLOOD_PRESSURE, "118", "76", "4 ngày trước"),
        HealthMetricSummary(MetricType.HEART_RATE, "72", measuredAt = "5 ngày trước"),
    )
}
