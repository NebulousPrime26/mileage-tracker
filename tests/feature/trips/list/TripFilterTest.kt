package com.nebulousprime26.mileage_tracker.feature.trips.list

import com.nebulousprime26.mileage_tracker.data.database.Trip
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class TripFilterTest {
    @Test
    fun `a month preset includes the whole local month across a clock change`() {
        val march = YearMonth.of(2026, 3).millisRange(ZoneId.of("Europe/Amsterdam"))
        val start = Instant.parse("2026-02-28T23:00:00Z").toEpochMilli()
        val next = Instant.parse("2026-03-31T22:00:00Z").toEpochMilli()
        val trips = listOf(start - 1, start, next - 1, next).mapIndexed { i, time -> trip(i.toLong(), startDate = time) }

        assertEquals(listOf(start, next - 1), trips.applyFilter(
            TripFilterSpec(startDateFrom = march.first, startDateTo = march.last)
        ).map { it.startDate })
    }

    @Test
    fun `blank text is inactive but an explicit business selection counts`() {
        val blank = TripFilterSpec(startPostalContains = "  ", licensePlateContains = "\t")
        assertEquals(0, blank.activeCount)
        val business = blank.copy(privateOnly = false, hideDrafts = true)
        assertEquals(2, business.activeCount)
    }

    @Test
    fun `date and distance bounds are inclusive and all apply`() {
        val trips = listOf(
            trip(id = 2L, startDate = 200L, distance = 20.0),
            trip(id = 1L, startDate = 100L, distance = 10.0),
            trip(id = 3L, startDate = 99L, distance = 15.0),
            trip(id = 4L, startDate = 201L, distance = 15.0),
            trip(id = 5L, startDate = 150L, distance = 9.5),
            trip(id = 6L, startDate = 150L, distance = 20.5),
        )

        val result = trips.applyFilter(
            TripFilterSpec(
                startDateFrom = 100L,
                startDateTo = 200L,
                minDistanceKm = 10.0,
                maxDistanceKm = 20.0,
            )
        )

        assertEquals(listOf(2L, 1L), result.map { it.id })
    }

    @Test
    fun `text filters combine case-insensitively and blank queries do not restrict trips`() {
        val matching = trip(id = 1L).copy(
            startPostalCode = "1234 AB",
            endPostalCode = "5678 CD",
            licensePlate = "XY-123",
        )
        val trips = listOf(
            matching,
            matching.copy(id = 2L, startPostalCode = "0000 ZZ"),
            matching.copy(id = 3L, endPostalCode = "0000 ZZ"),
            matching.copy(id = 4L, licensePlate = "ZZ-999"),
        )

        val result = trips.applyFilter(
            TripFilterSpec(
                startPostalContains = "34 a",
                endPostalContains = "78 c",
                licensePlateContains = "y-1",
            )
        )
        assertEquals(listOf(matching), result)
        assertEquals(
            trips,
            trips.applyFilter(
                TripFilterSpec(
                    startPostalContains = "  ",
                    endPostalContains = "\t",
                    licensePlateContains = "\n",
                )
            ),
        )
    }

    @Test
    fun `draft visibility and private or business selection combine independently`() {
        val privateTrip = trip(id = 1L, isPrivate = true)
        val privateDraft = trip(id = 2L, isPrivate = true, isDraft = true)
        val businessTrip = trip(id = 3L)
        val businessDraft = trip(id = 4L, isDraft = true)
        val trips = listOf(privateTrip, privateDraft, businessTrip, businessDraft)

        assertSame(trips, trips.applyFilter(TripFilterSpec()))
        assertEquals(
            listOf(privateTrip, businessTrip),
            trips.applyFilter(TripFilterSpec(hideDrafts = true)),
        )
        assertEquals(
            listOf(privateTrip),
            trips.applyFilter(TripFilterSpec(privateOnly = true, hideDrafts = true)),
        )
        assertEquals(
            listOf(businessTrip, businessDraft),
            trips.applyFilter(TripFilterSpec(privateOnly = false)),
        )
    }

    private fun trip(
        id: Long,
        startDate: Long = 100L,
        distance: Double = 10.0,
        isPrivate: Boolean = false,
        isDraft: Boolean = false,
    ) = Trip(
        id = id,
        startDate = startDate,
        endDate = startDate + 1000L,
        startPostalCode = "1234 AB",
        endPostalCode = "5678 CD",
        licensePlate = "AB-123",
        startMileage = 100.0,
        endMileage = 100.0 + distance,
        isPrivate = isPrivate,
        notes = "",
        isDraft = isDraft,
    )
}
