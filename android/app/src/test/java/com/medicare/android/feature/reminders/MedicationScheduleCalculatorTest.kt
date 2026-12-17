package com.medicare.android.feature.reminders

import com.medicare.android.core.network.MedicationReminderPlanDto
import com.medicare.android.core.network.ReminderTimeDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class MedicationScheduleCalculatorTest {

    private val vnZone = ZoneId.of("Asia/Ho_Chi_Minh")

    private fun plan(
        startsOn: String = "2026-12-10",
        endsOn: String? = "2026-12-31",
        times: List<ReminderTimeDto> = listOf(ReminderTimeDto("08:00", 127), ReminderTimeDto("20:00", 127)),
    ) = MedicationReminderPlanDto(
        id = 1L,
        medicationId = 6L,
        prescriptionItemId = 1L,
        medicationCode = "MED-1",
        medicationName = "Vitamin D3",
        doseText = "1 viên",
        startsOn = startsOn,
        endsOn = endsOn,
        timezone = "Asia/Ho_Chi_Minh",
        status = "active",
        times = times,
    )

    @Test
    fun picksLatestDueSlotTodayMatchingExactLocalTime() {
        val now = LocalDate.of(2026, 12, 17).atTime(LocalTime.of(15, 25)).atZone(vnZone).toEpochSecond()
        val expected = LocalDate.of(2026, 12, 17).atTime(LocalTime.of(8, 0)).atZone(vnZone).toEpochSecond()

        val due = MedicationScheduleCalculator.latestDueScheduledEpoch(plan(), now)
        assertEquals(expected, due)
    }

    @Test
    fun picksPreviousDaySlotWhenBeforeTodaysFirstDose() {
        val now = LocalDate.of(2026, 12, 17).atTime(LocalTime.of(6, 30)).atZone(vnZone).toEpochSecond()
        val expected = LocalDate.of(2026, 12, 16).atTime(LocalTime.of(20, 0)).atZone(vnZone).toEpochSecond()

        val due = MedicationScheduleCalculator.latestDueScheduledEpoch(plan(), now)
        assertEquals(expected, due)
    }

    @Test
    fun respectsWeekdaysMaskWhenFindingDueSlot() {
        // 2026-12-17 is Thursday (dayOfWeek = 4 -> bit 1<<3 = 8); schedule only on Monday (bit 1)
        val mondayOnly = plan(times = listOf(ReminderTimeDto("09:00", 1)))
        val now = LocalDate.of(2026, 12, 17).atTime(LocalTime.of(12, 0)).atZone(vnZone).toEpochSecond()
        val expectedMonday = LocalDate.of(2026, 12, 14).atTime(LocalTime.of(9, 0)).atZone(vnZone).toEpochSecond()

        val due = MedicationScheduleCalculator.latestDueScheduledEpoch(mondayOnly, now)
        assertEquals(expectedMonday, due)
    }

    @Test
    fun returnsNullWhenPlanHasNotReachedFirstDoseYet() {
        val startsToday = plan(startsOn = "2026-12-17", times = listOf(ReminderTimeDto("20:00", 127)))
        val now = LocalDate.of(2026, 12, 17).atTime(LocalTime.of(9, 0)).atZone(vnZone).toEpochSecond()

        assertNull(MedicationScheduleCalculator.latestDueScheduledEpoch(startsToday, now))
    }
}
