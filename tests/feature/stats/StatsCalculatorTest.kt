package com.nebulousprime26.mileage_tracker.feature.stats

import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.stats.model.MonthlyStats
import com.nebulousprime26.mileage_tracker.feature.stats.model.YearlyStats
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StatsCalculatorTest {
    @Test
    fun `empty and filtered-out inputs have no periods`() {
        assertTrue(StatsCalculator.yearlyStats(emptyList()).isEmpty())
        assertTrue(StatsCalculator.monthlyStats(emptyList()).isEmpty())
        assertTrue(StatsCalculator.cumulativeMileage(emptyList()).isEmpty())

        val trips = listOf(trip(start = 100L, distance = 10.0, duration = 1000L))
        assertTrue(StatsCalculator.yearlyStats(trips, start = 101L).isEmpty())
        assertTrue(StatsCalculator.monthlyStats(trips, end = 99L).isEmpty())
    }

    @Test
    fun `periods are sorted and retain category totals durations and draft counts`() {
        val trips = listOf(
            trip(date(2026, 1, 1), 10.0, 1000L, isPrivate = true),
            trip(date(2025, 12, 31), 30.0, 6000L),
            trip(date(2025, 12, 30), 20.0, 2000L, isPrivate = true),
            trip(date(2025, 12, 29), -5.0, -500L, isPrivate = true, isDraft = true),
            trip(date(2025, 1, 5), 5.0, 500L, isPrivate = true),
        )

        assertEquals(
            listOf(
                YearlyStats(
                    year = 2025,
                    privateMileage = 25.0,
                    businessMileage = 30.0,
                    privateDurationMillis = 2500L,
                    businessDurationMillis = 6000L,
                    privateTripCount = 3,
                    businessTripCount = 1,
                ),
                YearlyStats(
                    year = 2026,
                    privateMileage = 10.0,
                    businessMileage = 0.0,
                    privateDurationMillis = 1000L,
                    businessDurationMillis = 0L,
                    privateTripCount = 1,
                    businessTripCount = 0,
                ),
            ),
            StatsCalculator.yearlyStats(trips),
        )
        assertEquals(
            listOf(
                MonthlyStats(2025, 0, 5.0, 0.0, 500L, 0L, 1, 0),
                MonthlyStats(2025, 11, 20.0, 30.0, 2000L, 6000L, 2, 1),
                MonthlyStats(2026, 0, 10.0, 0.0, 1000L, 0L, 1, 0),
            ),
            StatsCalculator.monthlyStats(trips),
        )
    }

    @Test
    fun `date filters include both boundaries and compare trip start times`() {
        val trips = listOf(
            trip(start = 9L, distance = 100.0, duration = 1000L),
            trip(start = 10L, distance = 10.0, duration = 1000L),
            trip(start = 20L, distance = 20.0, duration = 1000L),
            trip(start = 21L, distance = 100.0, duration = 1000L),
        )

        assertEquals(30.0, StatsCalculator.yearlyStats(trips, 10L, 20L).single().totalMileage)
        assertEquals(30.0, StatsCalculator.monthlyStats(trips, 10L, 20L).single().totalMileage)
        assertEquals(120.0, StatsCalculator.yearlyStats(trips, start = 20L).single().totalMileage)
        assertEquals(110.0, StatsCalculator.monthlyStats(trips, end = 10L).single().totalMileage)
        assertTrue(StatsCalculator.yearlyStats(trips, start = 21L, end = 10L).isEmpty())
        assertTrue(StatsCalculator.monthlyStats(trips, start = 21L, end = 10L).isEmpty())
    }

    @Test
    fun `cumulative mileage carries across years without accumulating durations or counts`() {
        val months = listOf(
            MonthlyStats(2025, 11, 10.0, 20.0, 1000L, 2000L, 1, 1),
            MonthlyStats(2026, 0, 5.0, 15.0, 3000L, 4000L, 2, 2),
        )

        assertEquals(
            listOf(
                months[0],
                months[1].copy(privateMileage = 15.0, businessMileage = 35.0),
            ),
            StatsCalculator.cumulativeMileage(months),
        )
    }

    private fun date(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atTime(12, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun trip(
        start: Long,
        distance: Double,
        duration: Long,
        isPrivate: Boolean = false,
        isDraft: Boolean = false,
    ) = Trip(
        startDate = start,
        endDate = start + duration,
        startPostalCode = "",
        endPostalCode = "",
        licensePlate = "",
        startMileage = 100.0,
        endMileage = 100.0 + distance,
        isPrivate = isPrivate,
        notes = "",
        isDraft = isDraft,
    )
}
