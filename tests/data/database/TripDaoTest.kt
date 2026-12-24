package com.nebulousprime26.mileage_tracker.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class TripDaoTest {

    private lateinit var db: MileageDatabase
    private lateinit var dao: TripDao

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, MileageDatabase::class.java)
            .allowMainThreadQueries().build()
        dao = db.tripDao()
    }

    @After fun tearDown() { db.close() }

    @Test fun `maxEndMileage ignores drafts`() = runBlocking {
        dao.insert(trip(endMileage = 1000.0, isDraft = false))
        dao.insert(trip(endMileage = 2000.0, isDraft = true))
        dao.insert(trip(endMileage = 1500.0, isDraft = false))
        assertEquals(1500.0, dao.getMaxEndMileage().first())
    }

    @Test fun `lastEndPostalCode returns newest completed`() = runBlocking {
        dao.insert(trip(startDate = 100L, endPostalCode = "OLD", isDraft = false))
        dao.insert(trip(startDate = 300L, endPostalCode = "NEW", isDraft = false))
        dao.insert(trip(startDate = 200L, endPostalCode = "DRAFT", isDraft = true))
        assertEquals("NEW", dao.getLastEndPostalCode().first())
    }

    @Test fun `lastLicensePlate skips blanks and drafts`() = runBlocking {
        dao.insert(trip(startDate = 100L, licensePlate = "AB-123", isDraft = false))
        dao.insert(trip(startDate = 200L, licensePlate = "", isDraft = false))
        dao.insert(trip(startDate = 300L, licensePlate = "XY-789", isDraft = true))
        assertEquals("AB-123", dao.getLastLicensePlate().first())
    }

    private fun trip(
        startDate: Long = 0L,
        endPostalCode: String = "",
        licensePlate: String = "",
        endMileage: Double = 0.0,
        isDraft: Boolean = false,
    ) = Trip(
        startDate = startDate, endDate = startDate,
        startPostalCode = "", endPostalCode = endPostalCode,
        licensePlate = licensePlate,
        startMileage = 0.0, endMileage = endMileage,
        isPrivate = true, notes = "", isDraft = isDraft,
    )
}