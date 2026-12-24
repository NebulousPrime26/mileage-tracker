package com.nebulousprime26.mileage_tracker.feature.backup

import android.app.Application
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nebulousprime26.mileage_tracker.data.database.MileageDatabase
import com.nebulousprime26.mileage_tracker.data.database.Trip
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
class BackupViewModelTest {
    private lateinit var db: MileageDatabase
    private lateinit var viewModel: BackupViewModel

    @Before fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(app, MileageDatabase::class.java)
            .allowMainThreadQueries().build()
        viewModel = BackupViewModel(app, db.tripDao())
    }

    @After fun tearDown() { db.close() }

    @Test fun `submitting an import key waits for confirmation before replacing trips`() = runBlocking {
        val existingTrip = Trip(
            id = 1L,
            startDate = 100L,
            endDate = 200L,
            startPostalCode = "1234 AB",
            endPostalCode = "5678 CD",
            licensePlate = "AB-123",
            startMileage = 10.0,
            endMileage = 20.0,
            isPrivate = true,
            notes = "Keep until import is confirmed",
            isDraft = false,
        )
        db.tripDao().insert(existingTrip)
        val uri = Uri.parse("content://backups/selected.mlgbak")
        val key = "aabb ccdd ".repeat(8).trim()

        viewModel.beginImport(uri)
        assertEquals(BackupState.ImportAwaitingKey(uri), viewModel.backupState.value)

        viewModel.submitImportKey(uri, key)
        assertEquals(BackupState.ImportConfirming(uri, key), viewModel.backupState.value)
        assertEquals(listOf(existingTrip), db.tripDao().getAll().first())
    }

    @Test fun `dismissing an import clears confirmation before another file is chosen`() {
        val firstUri = Uri.parse("content://backups/first.mlgbak")
        val secondUri = Uri.parse("content://backups/second.mlgbak")
        viewModel.beginImport(firstUri)
        viewModel.submitImportKey(firstUri, "ab".repeat(32))

        viewModel.dismissBackupState()
        assertEquals(BackupState.Idle, viewModel.backupState.value)

        viewModel.beginImport(secondUri)
        assertEquals(BackupState.ImportAwaitingKey(secondUri), viewModel.backupState.value)
    }
}
