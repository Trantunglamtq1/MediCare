package com.medicare.healthmetrics;

import com.medicare.healthmetrics.domain.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

class HealthMetricFactoryTests {
    private final HealthMetricFactory factory = new HealthMetricFactory();

    @Test void acceptsTheFiveCanonicalTypesAndUnits() {
        assertThat(factory.create("weight", bd("70.5"), null, "kg", 100, null).metricType()).isEqualTo("weight");
        assertThat(factory.create("height", bd("175"), null, "cm", 100, null).unit()).isEqualTo("cm");
        assertThat(factory.create("heart_rate", bd("72"), null, "bpm", 100, null).unit()).isEqualTo("bpm");
        assertThat(factory.create("blood_pressure", bd("120"), bd("80"), "mmHg", 100, null).valueSecondary()).isEqualTo(bd("80"));
        assertThat(factory.create("blood_glucose", bd("5.5"), null, "mmol/L", 100, null).unit()).isEqualTo("mmol/L");
    }

    @Test void rejectsWrongUnitsRangesAndPressureShape() {
        assertThatThrownBy(() -> factory.create("weight", bd("70"), null, "lb", 100, null)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> factory.create("height", bd("20"), null, "cm", 100, null)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> factory.create("blood_pressure", bd("80"), bd("120"), "mmHg", 100, null)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> factory.create("heart_rate", bd("72"), bd("1"), "bpm", 100, null)).hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> factory.create("unknown", bd("1"), null, "kg", 100, null)).hasMessage("INVALID_INPUT");
    }

    private BigDecimal bd(String value) { return new BigDecimal(value); }
}
