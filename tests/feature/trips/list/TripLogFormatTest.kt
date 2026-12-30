package com.nebulousprime26.mileage_tracker.feature.trips.list

import com.nebulousprime26.mileage_tracker.data.database.Trip
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test

class TripLogFormatTest {
    private val format = TripLogFormat(Locale.forLanguageTag("nl-NL"), ZoneId.of("Europe/Amsterdam"))
    private val start = Instant.parse("2026-12-28T22:30:00Z").toEpochMilli()
    private val nextDay = Instant.parse("2026-12-28T23:15:00Z").toEpochMilli()
    private val trip = Trip(
        startDate = start, endDate = nextDay, startPostalCode = "1012 AB", endPostalCode = "3011 CD",
        licensePlate = "", startMileage = 10.0, endMileage = 20.0, isPrivate = false, notes = "", isDraft = false,
    )

    @Test
    fun `an overnight trip belongs to its local start day and shows the end date`() {
        assertEquals(LocalDate.of(2026, 12, 28), format.day(start))
        assertEquals(LocalDate.of(2026, 12, 29), format.day(nextDay))
        assertEquals("23:30 – ${format.dayHeading(format.day(nextDay), compact = true)} 00:15", format.timeRange(trip, false))
    }

    @Test
    fun `English period filters show the local day before the month and a comma before the year`() {
        val english = TripLogFormat(Locale.US, ZoneId.of("Europe/Amsterdam"))
        assertEquals("29 Dec, 2026", english.periodDateLabel(nextDay))
    }

    @Test
    fun `compact day headings are shorter but still distinguish years in English and Dutch`() {
        val day = LocalDate.of(2026, 9, 30)
        for (locale in listOf(Locale.UK, Locale.forLanguageTag("nl-NL"))) {
            val labels = TripLogFormat(locale, ZoneId.of("Europe/Amsterdam"))
            val compact = labels.dayHeading(day, compact = true)
            assertTrue(compact.length < labels.dayHeading(day, compact = false).length)
            assertTrue(compact != labels.dayHeading(day.plusYears(1), compact = true))
        }
    }

    @Test
    fun `a draft without an end time does not repeat the start as an arrival`() {
        val draft = trip.copy(isDraft = true, endDate = start)
        assertEquals("23:30", format.timeRange(draft, false))
        assertEquals("${format.dayHeading(format.day(start), compact = true)} 23:30", format.timeRange(draft, true))
    }

    @Test
    fun `a Dutch distance filter shows its exact bound rather than the rounded row value`() {
        assertEquals("12,3", format.distanceLabel(12.34))
        assertEquals("12,34", format.distanceInput(12.34))
    }

    @Test
    fun `distance edits round trip without grouping and accept a decimal keyboard in either language`() {
        assertEquals("1234,75", format.distanceInput(1234.75))
        for (locale in listOf(Locale.UK, Locale.forLanguageTag("nl-NL"))) {
            val labels = TripLogFormat(locale, ZoneId.of("Europe/Amsterdam"))
            assertEquals(1234.75, labels.parseDistanceInput(labels.distanceInput(1234.75)))
            assertEquals(0.5, labels.parseDistanceInput("0,5"))
            assertEquals(0.5, labels.parseDistanceInput("0.5"))
            assertNull(labels.parseDistanceInput("12,3.4"))
            assertNull(labels.parseDistanceInput("-2"))
        }
    }
}
