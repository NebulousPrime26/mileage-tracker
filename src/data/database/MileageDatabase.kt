package com.nebulousprime26.mileage_tracker.data.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Trip::class],
    version = 2,
    exportSchema = true
)
abstract class MileageDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
}