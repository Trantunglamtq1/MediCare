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

object HealthMetricValidator {
    fun validate(type: MetricType, primary: Double?, secondary: Double?): String? {
        if (primary == null || primary.isNaN() || primary <= 0.0) {
            return "Vui lòng nhập giá trị ${type.label.lowercase()} hợp lệ."
        }
        return when (type) {
            MetricType.WEIGHT -> if (primary < 0.1 || primary > 500.0) "Cân nặng phải nằm trong khoảng 0.1 – 500 kg." else null
            MetricType.HEIGHT -> if (primary < 30.0 || primary > 250.0) "Chiều cao phải nằm trong khoảng 30 – 250 cm." else null
            MetricType.HEART_RATE -> if (primary < 20.0 || primary > 300.0) "Nhịp tim phải nằm trong khoảng 20 – 300 bpm." else null
            MetricType.BLOOD_GLUCOSE -> if (primary < 0.1 || primary > 100.0) "Đường huyết phải nằm trong khoảng 0.1 – 100 mmol/L." else null
            MetricType.BLOOD_PRESSURE -> when {
                secondary == null || secondary.isNaN() || secondary <= 0.0 -> "Vui lòng nhập cả huyết áp tâm thu và tâm trương."
                primary < 40.0 || primary > 300.0 -> "Huyết áp tâm thu phải nằm trong khoảng 40 – 300 mmHg."
                secondary < 20.0 || secondary > 200.0 -> "Huyết áp tâm trương phải nằm trong khoảng 20 – 200 mmHg."
                primary <= secondary -> "Huyết áp tâm thu phải lớn hơn huyết áp tâm trương."
                else -> null
            }
        }
    }
}
