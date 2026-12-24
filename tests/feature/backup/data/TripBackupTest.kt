package com.nebulousprime26.mileage_tracker.feature.backup.data

import com.nebulousprime26.mileage_tracker.data.database.Trip
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class TripBackupTest {
    @Test fun `existing version one backup retains every trip field`() {
        val backup = """
            {
                "formatVersion": 1,
                "trips": [{
                    "id": 7,
                    "startDate": 1704000000000,
                    "endDate": 1704003600000,
                    "startPostalCode": "1234 AB",
                    "endPostalCode": "5678 CD",
                    "licensePlate": "AB-123",
                    "startMileage": 123.5,
                    "endMileage": 148.75,
                    "isPrivate": false,
                    "notes": "Synthetic backup fixture",
                    "isDraft": true
                }]
            }
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val expected = Trip(
            id = 7L,
            startDate = 1704000000000L,
            endDate = 1704003600000L,
            startPostalCode = "1234 AB",
            endPostalCode = "5678 CD",
            licensePlate = "AB-123",
            startMileage = 123.5,
            endMileage = 148.75,
            isPrivate = false,
            notes = "Synthetic backup fixture",
            isDraft = true,
        )

        assertEquals(listOf(expected), TripBackup.deserializeTrips(backup))
        assertEquals(listOf(expected), TripBackup.deserializeTrips(TripBackup.serializeTrips(listOf(expected))))
    }
}
