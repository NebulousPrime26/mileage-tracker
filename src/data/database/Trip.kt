package com.nebulousprime26.mileage_tracker.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startDate: Long, /** Start of trip (in epoch millis). */
    val endDate: Long, /** End of trip (in epoch millis). Placeholder for drafts. */
    val startPostalCode: String,
    val endPostalCode: String,
    val licensePlate: String,
    val startMileage: Double, /** Odometer at start of trip. */
    val endMileage: Double, /** Odometer at end of trip. Placeholder for drafts. */
    val isPrivate: Boolean, /** Whether it's a private or business trip. */
    val notes: String,
    val isDraft: Boolean, /** True when the trip was saved without completing all required fields. */
) {
    val distance: Double
        get() = (endMileage - startMileage).coerceAtLeast(0.0)

    val durationMillis: Long
        get() = (endDate - startDate).coerceAtLeast(0L)
}