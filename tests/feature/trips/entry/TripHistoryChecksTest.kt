package com.nebulousprime26.mileage_tracker.feature.trips.entry

import com.nebulousprime26.mileage_tracker.data.database.Trip
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class TripHistoryChecksTest {
    private fun trip(id: Long, date: Long, start: Double, end: Double) = Trip(
        id = id, startDate = date, endDate = date,
        startPostalCode = "", endPostalCode = "", licensePlate = "",
        startMileage = start, endMileage = end, isPrivate = true, notes = "", isDraft = false,
    )

    @Test
    fun `uses first overlap and historical mileage extremes excluding the edited trip`() {
        val edited = trip(1, 0, 0.0, 1000.0)
        val first = trip(2, 20, 12.0, 17.0)
        val highestEarlier = trip(3, 5, 0.0, 16.0)
        val lowestLater = trip(4, 40, 14.0, 21.0)
        val history = listOf(edited, first, trip(5, 10, 4.0, 9.0), highestEarlier,
            trip(6, 30, 20.0, 25.0), lowestLater)
        assertEquals(
            TripHistoryChecks(first, highestEarlier, lowestLater),
            checkTripHistory(history, edited.id, 20, 10.0, 20.0),
        )
    }

    @Test
    fun `touching ranges do not overlap and missing readings skip their checks`() {
        val before = trip(1, 10, 0.0, 10.0)
        val after = trip(2, 30, 20.0, 30.0)
        val history = listOf(before, after)
        assertEquals(TripHistoryChecks(null, before, after), checkTripHistory(history, null, 20, 10.0, 20.0))
        assertEquals(TripHistoryChecks(null, null, after), checkTripHistory(history, null, 20, null, 25.0))
        assertEquals(TripHistoryChecks(null, before, null), checkTripHistory(history, null, 20, 5.0, null))
    }
}
