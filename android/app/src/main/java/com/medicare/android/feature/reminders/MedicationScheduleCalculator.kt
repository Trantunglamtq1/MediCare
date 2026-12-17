package com.medicare.android.feature.reminders

import com.medicare.android.core.network.MedicationReminderPlanDto
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object MedicationScheduleCalculator {
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /**
     * Computes the latest valid scheduled dose epoch (in seconds) that is <= [nowEpochSeconds]
     * and matches the plan's date bounds, timezone, weekdaysMask, and HH:mm schedule times.
     */
    fun latestDueScheduledEpoch(plan: MedicationReminderPlanDto, nowEpochSeconds: Long): Long? {
        if (plan.times.isEmpty() || nowEpochSeconds <= 0L) return null
        val zone = runCatching { ZoneId.of(plan.timezone.trim()) }
            .getOrDefault(ZoneId.of("Asia/Ho_Chi_Minh"))
        val startsOn = runCatching { LocalDate.parse(plan.startsOn) }.getOrNull() ?: return null
        val endsOn = plan.endsOn?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (endsOn != null && endsOn.isBefore(startsOn)) return null

        val today = Instant.ofEpochSecond(nowEpochSeconds).atZone(zone).toLocalDate()
        if (today.isBefore(startsOn)) return null

        val latestDate = if (endsOn != null && endsOn.isBefore(today)) endsOn else today
        val earliestCheckDate = maxOf(startsOn, latestDate.minusDays(14))

        var cursor = latestDate
        var bestEpoch: Long? = null
        while (!cursor.isBefore(earliestCheckDate)) {
            val dayBit = 1 shl (cursor.dayOfWeek.value - 1)
            for (slot in plan.times) {
                if ((slot.weekdaysMask and dayBit) == 0) continue
                val localTime = runCatching { LocalTime.parse(slot.localTime.trim(), timeFormatter) }.getOrNull() ?: continue
                val epoch = cursor.atTime(localTime).atZone(zone).toEpochSecond()
                if (epoch <= nowEpochSeconds && (bestEpoch == null || epoch > bestEpoch)) {
                    bestEpoch = epoch
                }
            }
            if (bestEpoch != null) return bestEpoch
            cursor = cursor.minusDays(1)
        }
        return null
    }
}
