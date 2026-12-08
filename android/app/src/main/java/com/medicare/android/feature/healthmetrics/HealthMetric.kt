package com.medicare.android.feature.healthmetrics

enum class MetricType(val label: String, val unit: String) {
    WEIGHT("Cân nặng", "kg"),
    HEIGHT("Chiều cao", "cm"),
    HEART_RATE("Nhịp tim", "bpm"),
    BLOOD_PRESSURE("Huyết áp", "mmHg"),
    BLOOD_GLUCOSE("Đường huyết", "mmol/L");

    companion object {
        fun fromApi(value: String) = entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: WEIGHT
    }
}

data class HealthMetricSummary(
    val type: MetricType,
    val primary: String,
    val secondary: String? = null,
    val measuredAt: Long,
)
