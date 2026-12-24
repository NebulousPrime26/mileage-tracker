package com.nebulousprime26.mileage_tracker.feature.stats.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class MonthlyStatsTest {

    @Test
    fun labelFormatsJan24() {
        assertEquals("Jan 24", monthly(2024, 0).label)
    }

    @Test
    fun labelFormatsDec99() {
        assertEquals("Dec 99", monthly(1999, 11).label)
    }

    @Test
    fun labelFallsBackForInvalidMonth() {
        assertEquals("? 24", monthly(2024, 12).label)
    }

    @Test
    fun totalsAggregate() {
        val s = monthly(
            year = 2024, month = 5,
            privateMileage = 10.0, businessMileage = 30.0,
            privateDurationMillis = 1_000L, businessDurationMillis = 2_000L,
        )
        assertEquals(40.0, s.totalMileage)
        assertEquals(3_000L, s.totalDurationMillis)
    }

    private fun monthly(
        year: Int, month: Int,
        privateMileage: Double = 0.0, businessMileage: Double = 0.0,
        privateDurationMillis: Long = 0L, businessDurationMillis: Long = 0L,
        privateTripCount: Int = 0, businessTripCount: Int = 0,
    ) = MonthlyStats(
        year, month,
        privateMileage, businessMileage,
        privateDurationMillis, businessDurationMillis,
        privateTripCount, businessTripCount,
    )
}