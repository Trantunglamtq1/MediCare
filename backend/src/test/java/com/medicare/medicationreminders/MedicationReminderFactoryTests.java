package com.medicare.medicationreminders;

import com.medicare.medicationreminders.domain.MedicationReminderFailure;
import com.medicare.medicationreminders.domain.MedicationReminderPlanFactory;
import com.medicare.medicationreminders.domain.MedicationReminderTime;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class MedicationReminderFactoryTests {
    private final MedicationReminderPlanFactory factory = new MedicationReminderPlanFactory();

    @Test void validatesTimezoneTimeWeekdaysAndDateRange() {
        var valid = factory.create(7, null, "1 tablet", LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 20), "Asia/Ho_Chi_Minh",
                List.of(new MedicationReminderTime(null, "08:00", 127)));
        assertThat(valid.timezone()).isEqualTo("Asia/Ho_Chi_Minh");
        assertThatThrownBy(() -> factory.create(7, null, "1 tablet", LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 7), "UTC", List.of(new MedicationReminderTime(null, "08:00", 127))))
                .hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> factory.create(7, null, "1 tablet", LocalDate.of(2026, 12, 8),
                null, "Bad/Zone", List.of(new MedicationReminderTime(null, "08:00", 127))))
                .hasMessage("INVALID_INPUT");
        assertThatThrownBy(() -> factory.create(7, null, "1 tablet", LocalDate.of(2026, 12, 8),
                null, "UTC", List.of(new MedicationReminderTime(null, "25:00", 127))))
                .hasMessage("INVALID_INPUT");
    }
}
