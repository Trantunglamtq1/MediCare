package com.medicare.android.feature.healthmetrics

enum class MetricType(val apiKey: String, val label: String, val unit: String) {
    WEIGHT("weight", "Cân nặng", "kg"),
    HEIGHT("height", "Chiều cao", "cm"),
    HEART_RATE("heart_rate", "Nhịp tim", "bpm"),
    BLOOD_PRESSURE("blood_pressure", "Huyết áp", "mmHg"),
    BLOOD_GLUCOSE("blood_glucose", "Đường huyết", "mmol/L");

    companion object {
        fun fromApi(value: String): MetricType =
            entries.firstOrNull { it.apiKey.equals(value, ignoreCase = true) || it.name.equals(value, ignoreCase = true) } ?: WEIGHT
    }
}

data class HealthMetricItem(
    val id: Long,
    val type: MetricType,
    val primary: String,
    val secondary: String?,
    val unit: String,
    val measuredAt: Long,
    val note: String?,
    val version: Long,
)
