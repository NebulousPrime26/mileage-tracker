package com.nebulousprime26.mileage_tracker.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nebulousprime26.mileage_tracker.data.database.migrations.ALL_MIGRATIONS
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [35])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DatabaseMigrationTest {
    private lateinit var context: Context
    private var database: MileageDatabase? = null

    private val savedTrip = Trip(
        id = 7L,
        startDate = 1_000L,
        endDate = 3_000L,
        startPostalCode = "1234 AB",
        endPostalCode = "5678 CD",
        licensePlate = "AB-123-C",
        startMileage = 1_000.0,
        endMileage = 1_025.5,
        isPrivate = true,
        notes = "Saved before the package move",
        isDraft = true,
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(DATABASE_NAME)
    }

    @After
    fun tearDown() {
        database?.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun `version one database migrates without losing trip data`() = runBlocking {
        createHistoricalDatabase(
            version = 1,
            privateColumn = "privateUse",
            identityHash = "b1e65c01bf2814d6db03b3a9778a361b",
        )

        assertEquals(savedTrip, openDatabase().tripDao().getById(savedTrip.id).first())
    }

    @Test
    fun `version two database reopens after the package move`() = runBlocking {
        createHistoricalDatabase(
            version = 2,
            privateColumn = "isPrivate",
            identityHash = "7ba7c8000347e6eef6ff853092a33f92",
        )

        assertEquals(savedTrip, openDatabase().tripDao().getById(savedTrip.id).first())
    }

    private fun openDatabase(): MileageDatabase =
        Room.databaseBuilder(context, MileageDatabase::class.java, DATABASE_NAME)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
            .also { database = it }

    private fun createHistoricalDatabase(
        version: Int,
        privateColumn: String,
        identityHash: String,
    ) {
        val file = context.getDatabasePath(DATABASE_NAME)
        val directory = checkNotNull(file.parentFile)
        check(directory.isDirectory || directory.mkdirs()) {
            "Could not create the test database directory"
        }

        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            // These columns and hashes preserve the checked-in historical contracts.
            db.execSQL(
                """
                CREATE TABLE trips (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    startDate INTEGER NOT NULL,
                    endDate INTEGER NOT NULL,
                    startPostalCode TEXT NOT NULL,
                    endPostalCode TEXT NOT NULL,
                    licensePlate TEXT NOT NULL,
                    startMileage REAL NOT NULL,
                    endMileage REAL NOT NULL,
                    $privateColumn INTEGER NOT NULL,
                    notes TEXT NOT NULL,
                    isDraft INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)"
            )
            db.execSQL(
                "INSERT INTO room_master_table (id, identity_hash) VALUES (42, ?)",
                arrayOf(identityHash),
            )
            db.execSQL(
                """
                INSERT INTO trips (
                    id, startDate, endDate, startPostalCode, endPostalCode,
                    licensePlate, startMileage, endMileage, $privateColumn, notes, isDraft
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf(
                    savedTrip.id,
                    savedTrip.startDate,
                    savedTrip.endDate,
                    savedTrip.startPostalCode,
                    savedTrip.endPostalCode,
                    savedTrip.licensePlate,
                    savedTrip.startMileage,
                    savedTrip.endMileage,
                    if (savedTrip.isPrivate) 1 else 0,
                    savedTrip.notes,
                    if (savedTrip.isDraft) 1 else 0,
                ),
            )
            db.version = version
        }
    }

    private companion object {
        const val DATABASE_NAME = "package-refactor-test.db"
    }
}
