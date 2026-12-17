package com.medicare.android.feature.healthmetrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthMetricChartBuilderTest {

    private fun item(id: Long, type: MetricType, primary: String, secondary: String? = null, at: Long) =
        HealthMetricItem(id, type, primary, secondary, type.unit, at, null, 0L)

    @Test
    fun buildsChronologicalSeriesAndCapsAtMaxPoints() {
        val rows = (1..15).map { i ->
            item(i.toLong(), MetricType.WEIGHT, "${60 + i}", at = 1_700_000_000L + (16 - i) * 86400L)
        }
        val series = HealthMetricChartBuilder.build(rows, MetricType.WEIGHT, maxPoints = 12)
        assertEquals(12, series.points.size)
        assertTrue(series.points.first().measuredAt < series.points.last().measuredAt)
        assertEquals(61.0, series.latest!!.primary, 0.001)
    }

    @Test
    fun includesDiastolicValuesInBloodPressureRange() {
        val rows = listOf(
            item(1, MetricType.BLOOD_PRESSURE, "120", "75", 1_700_000_000L),
            item(2, MetricType.BLOOD_PRESSURE, "135", "85", 1_700_086_400L),
            item(3, MetricType.WEIGHT, "65", null, 1_700_086_400L),
        )
        val series = HealthMetricChartBuilder.build(rows, MetricType.BLOOD_PRESSURE)
        assertEquals(2, series.points.size)
        assertTrue(series.minValue < 75.0)
        assertTrue(series.maxValue > 135.0)
    }
}
