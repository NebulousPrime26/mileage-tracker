package com.nebulousprime26.mileage_tracker.data.database

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class TripTest {

    @Test
    fun distanceIsEndMinusStart() {
        val t = trip(startMileage = 1_000.0, endMileage = 1_250.5)
        assertEquals(250.5, t.distance)
    }

    @Test
    fun distanceClampsNegativeToZero() {
        val t = trip(startMileage = 2_000.0, endMileage = 1_500.0)
        assertEquals(0.0, t.distance)
    }

    @Test
    fun durationIsEndMinusStart() {
        val t = trip(startDate = 1_000_000L, endDate = 4_600_000L)
        assertEquals(3_600_000L, t.durationMillis)
    }

    @Test
    fun durationClampsNegativeToZero() {
        val t = trip(startDate = 5_000L, endDate = 2_000L)
        assertEquals(0L, t.durationMillis)
    }

    private fun trip(
        startDate: Long = 0L, endDate: Long = 0L,
        startMileage: Double = 0.0, endMileage: Double = 0.0,
    ) = Trip(
        startDate = startDate,
        endDate = endDate,
        startPostalCode = "",
        endPostalCode = "",
        licensePlate = "",
        startMileage = startMileage,
        endMileage = endMileage,
        isPrivate = true,
        notes = "",
        isDraft = false,
    )
}