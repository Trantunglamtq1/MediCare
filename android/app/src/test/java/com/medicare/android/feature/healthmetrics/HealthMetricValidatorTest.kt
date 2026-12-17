package com.medicare.android.feature.healthmetrics

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class HealthMetricValidatorTest {

    @Test
    fun acceptsValidValuesWithinBackendBounds() {
        assertNull(HealthMetricValidator.validate(MetricType.WEIGHT, 65.5, null))
        assertNull(HealthMetricValidator.validate(MetricType.HEIGHT, 170.0, null))
        assertNull(HealthMetricValidator.validate(MetricType.HEART_RATE, 72.0, null))
        assertNull(HealthMetricValidator.validate(MetricType.BLOOD_GLUCOSE, 5.4, null))
        assertNull(HealthMetricValidator.validate(MetricType.BLOOD_PRESSURE, 120.0, 80.0))
    }

    @Test
    fun rejectsOutOfBoundsAndInvalidBloodPressure() {
        assertNotNull(HealthMetricValidator.validate(MetricType.WEIGHT, 600.0, null))
        assertNotNull(HealthMetricValidator.validate(MetricType.HEIGHT, 20.0, null))
        assertNotNull(HealthMetricValidator.validate(MetricType.HEART_RATE, 10.0, null))
        assertNotNull(HealthMetricValidator.validate(MetricType.BLOOD_GLUCOSE, 150.0, null))
        assertNotNull(HealthMetricValidator.validate(MetricType.BLOOD_PRESSURE, 120.0, null))
        assertNotNull(HealthMetricValidator.validate(MetricType.BLOOD_PRESSURE, 80.0, 90.0))
        assertNotNull(HealthMetricValidator.validate(MetricType.BLOOD_PRESSURE, 350.0, 90.0))
    }
}
