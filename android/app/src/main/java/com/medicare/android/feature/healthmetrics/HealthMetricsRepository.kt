package com.medicare.android.feature.healthmetrics

import com.medicare.android.core.network.MedicareApiClient

interface HealthMetricsRepository {
    suspend fun list(type: MetricType? = null): List<HealthMetricItem>
    suspend fun create(type: MetricType, primary: Double, secondary: Double?, note: String?)
    suspend fun update(item: HealthMetricItem, type: MetricType, primary: Double, secondary: Double?, note: String?)
    suspend fun hide(id: Long)
}

class ApiHealthMetricsRepository(private val api: MedicareApiClient) : HealthMetricsRepository {
    override suspend fun list(type: MetricType?): List<HealthMetricItem> =
        api.listHealthMetrics(type?.apiKey).map { dto ->
            HealthMetricItem(
                id = dto.id,
                type = MetricType.fromApi(dto.metricType),
                primary = dto.valuePrimary,
                secondary = dto.valueSecondary,
                unit = dto.unit,
                measuredAt = dto.measuredAt,
                note = dto.note,
                version = dto.version,
            )
        }

    override suspend fun create(type: MetricType, primary: Double, secondary: Double?, note: String?) {
        api.createHealthMetric(
            metricType = type.apiKey,
            valuePrimary = primary,
            valueSecondary = if (type == MetricType.BLOOD_PRESSURE) secondary else null,
            unit = type.unit,
            measuredAt = System.currentTimeMillis() / 1000,
            note = note,
        )
    }

    override suspend fun update(item: HealthMetricItem, type: MetricType, primary: Double, secondary: Double?, note: String?) {
        api.updateHealthMetric(
            id = item.id,
            version = item.version,
            metricType = type.apiKey,
            valuePrimary = primary,
            valueSecondary = if (type == MetricType.BLOOD_PRESSURE) secondary else null,
            unit = type.unit,
            measuredAt = item.measuredAt,
            note = note,
        )
    }

    override suspend fun hide(id: Long) {
        api.hideHealthMetric(id)
    }
}
