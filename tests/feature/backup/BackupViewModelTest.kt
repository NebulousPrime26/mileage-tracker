package com.nebulousprime26.mileage_tracker.feature.backup

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nebulousprime26.mileage_tracker.data.database.MileageDatabase
import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.backup.data.BackupEncryption
import com.nebulousprime26.mileage_tracker.feature.backup.data.TripBackup
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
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

    private suspend inline fun <reified T : BackupState> awaitState(noinline matches: (T) -> Boolean = { true }): T =
        withTimeout(10_000) {
            val result = async { viewModel.backupState.filterIsInstance<T>().first { matches(it) } }
            while (!result.isCompleted) {
                shadowOf(Looper.getMainLooper()).idle()
                delay(1)
            }
            result.await()
        }

    @Test fun `preview and cancel keep trips intact and only confirmation replaces them`() = runBlocking {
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
        val restored = listOf(existingTrip.copy(id = 3), existingTrip.copy(id = 4))
        val backup = BackupEncryption.encrypt(TripBackup.serializeTrips(restored))
        val key = BackupEncryption.formatKey(backup.key)
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { backup.blob.inputStream() }

        viewModel.beginImport(uri)
        val file = awaitState<BackupState.ImportAwaitingKey>()
        val wrongKey = (if (key.first() == '0') "1" else "0") + key.drop(1)
        viewModel.submitImportKey(uri, wrongKey)
        val failed = awaitState<BackupState.ImportAwaitingKey> { it.error != null }
        assertEquals(file.uri, failed.uri)
        assertEquals(listOf(existingTrip), db.tripDao().getAll().first())
        viewModel.submitImportKey(uri, key)
        val preview = awaitState<BackupState.ImportConfirming>()
        assertEquals(1, preview.existingCount)
        assertEquals(restored, preview.trips)
        viewModel.cancelImportConfirmation()
        assertEquals(file, viewModel.backupState.value)
        assertEquals(listOf(existingTrip), db.tripDao().getAll().first())

        viewModel.submitImportKey(uri, key)
        awaitState<BackupState.ImportConfirming>()
        viewModel.confirmImport()
        assertEquals(BackupState.Imported(2), awaitState<BackupState.Imported>())
        assertEquals(restored.sortedByDescending { it.id }, db.tripDao().getAll().first())
    }
}
