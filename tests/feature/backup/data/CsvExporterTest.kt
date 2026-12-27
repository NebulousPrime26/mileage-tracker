package com.nebulousprime26.mileage_tracker.feature.backup.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.nebulousprime26.mileage_tracker.data.database.Trip
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "nl")
class CsvExporterTest {
    @Test
    fun `writes Dutch UTF-8 CSV with quoted notes and stable chronological ordering`() {
        val noon = LocalDateTime.of(2025, 1, 15, 12, 0)
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val trip = Trip(
            id = 2L, startDate = noon, endDate = noon + 60_000,
            startPostalCode = "1234", endPostalCode = "5678", licensePlate = "AB",
            startMileage = 10.0, endMileage = 12.5, isPrivate = true,
            notes = "Caf\u00e9, \"one\"\nreturn", isDraft = false,
        )
        val later = trip.copy(id = 3, startDate = noon + 60_000, endDate = noon + 120_000, notes = "last")
        val tied = trip.copy(id = 1, isPrivate = false, notes = "second")
        val context = ApplicationProvider.getApplicationContext<Context>()
        val output = writeSharedCsvFile(context, listOf(later, trip, tied))
        val expected = "Rit #,Start,Einde,Start postcode,Eind postcode,Kenteken,Beginstand," +
            "Eindstand,Afstand (km),Priv\u00e9,Notities\n" +
            "1,2025-01-15 12:00,2025-01-15 12:01,1234,5678,AB,10.0,12.5,2.5,Ja,\"Caf\u00e9, \"\"one\"\"\nreturn\"\n" +
            "2,2025-01-15 12:00,2025-01-15 12:01,1234,5678,AB,10.0,12.5,2.5,Nee,second\n" +
            "3,2025-01-15 12:01,2025-01-15 12:02,1234,5678,AB,10.0,12.5,2.5,Ja,last\n"
        assertArrayEquals(expected.toByteArray(Charsets.UTF_8), output.readBytes())
    }
}
