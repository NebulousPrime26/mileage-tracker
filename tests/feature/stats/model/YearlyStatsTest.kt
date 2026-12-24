package com.nebulousprime26.mileage_tracker.feature.stats.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class YearlyStatsTest {

    @Test
    fun totalMileageSumsPrivateAndBusiness() {
        val stats = yearly(privateMileage = 100.0, businessMileage = 250.5)
        assertEquals(350.5, stats.totalMileage)
    }

    @Test
    fun totalDurationMillisSumsBoth() {
        val stats = yearly(
            privateDurationMillis = 3_600_000L,
            businessDurationMillis = 1_800_000L,
        )
        assertEquals(5_400_000L, stats.totalDurationMillis)
    }

    @Test
    fun privateAverageIsZeroWhenNoPrivateTrips() {
        val stats = yearly(privateDurationMillis = 0L, privateTripCount = 0)
        assertEquals(0L, stats.privateAverageDurationMillis)
    }

    @Test
    fun privateAverageDividesCorrectly() {
        val stats = yearly(privateDurationMillis = 10_000L, privateTripCount = 4)
        assertEquals(2_500L, stats.privateAverageDurationMillis)
    }

    @Test
    fun totalAverageIsZeroWhenNoTrips() {
        val stats = yearly(privateTripCount = 0, businessTripCount = 0)
        assertEquals(0L, stats.totalAverageDurationMillis)
    }

    @Test
    fun totalAverageAveragesAcrossBothTypes() {
        val stats = yearly(
            privateDurationMillis = 6_000L, privateTripCount = 2,
            businessDurationMillis = 4_000L, businessTripCount = 3,
        )
        assertEquals(2_000L, stats.totalAverageDurationMillis)  // 10 000 / 5
    }

    private fun yearly(
        privateMileage: Double = 0.0,
        businessMileage: Double = 0.0,
        privateDurationMillis: Long = 0L,
        businessDurationMillis: Long = 0L,
        privateTripCount: Int = 0,
        businessTripCount: Int = 0,
    ) = YearlyStats(
        year = 2024,
        privateMileage = privateMileage,
        businessMileage = businessMileage,
        privateDurationMillis = privateDurationMillis,
        businessDurationMillis = businessDurationMillis,
        privateTripCount = privateTripCount,
        businessTripCount = businessTripCount,
    )
}