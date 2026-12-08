package com.medicare.android.feature.healthmetrics

import com.medicare.android.core.network.MedicareApiClient

interface HealthMetricsRepository {
    suspend fun list(): List<HealthMetricSummary>
    suspend fun createWeight(value: Double, note: String?)
}

class ApiHealthMetricsRepository(private val api: MedicareApiClient) : HealthMetricsRepository {
    override suspend fun list() = api.healthMetrics().map { metric ->
        HealthMetricSummary(MetricType.fromApi(metric.type), metric.primary, metric.secondary, metric.measuredAt)
    }

    override suspend fun createWeight(value: Double, note: String?) { api.createWeight(value, note) }
}
