package com.nebulousprime26.mileage_tracker.core.time

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Isolated
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.TimeZone
import kotlin.test.assertEquals

@Isolated
class DatePickerConversionsTest {
    @Test
    fun `picker dates preserve the local calendar day on either side of UTC`() {
        val day = LocalDate.of(2026, 12, 24)
        val pickerDate = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        for (zoneName in listOf("Pacific/Kiritimati", "America/Los_Angeles")) {
            inTimeZone(zoneName) {
                val zone = ZoneId.of(zoneName)
                for (time in listOf(LocalTime.of(0, 15), LocalTime.of(23, 45))) {
                    val instant = day.atTime(time).atZone(zone).toInstant().toEpochMilli()
                    assertEquals(pickerDate, toUtcDateMillis(instant))
                }
                assertEquals(
                    day.atStartOfDay(zone).toInstant().toEpochMilli(),
                    startOfDayLocal(pickerDate),
                )
                assertEquals(
                    day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L,
                    endOfDayLocal(pickerDate),
                )
            }
        }
    }

    @Test
    fun `local filter bounds include the whole day across daylight saving changes`() {
        inTimeZone("America/Los_Angeles") {
            val zone = ZoneId.of("America/Los_Angeles")
            for ((day, hours) in listOf(
                LocalDate.of(2026, 3, 8) to 23L,
                LocalDate.of(2026, 11, 1) to 25L,
            )) {
                val pickerDate = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                val start = startOfDayLocal(pickerDate)
                val end = endOfDayLocal(pickerDate)

                assertEquals(day.atStartOfDay(zone).toInstant().toEpochMilli(), start)
                assertEquals(day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L, end)
                assertEquals(hours * 3_600_000L, end - start + 1L)
            }
        }
    }

    private fun inTimeZone(name: String, action: () -> Unit) {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone(name))
            action()
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
