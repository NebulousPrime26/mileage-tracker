package com.nebulousprime26.mileage_tracker.db.local

import androidx.room.Entity
import androidx.room.PrimaryKey

private const val ID = "id"
private const val START_DATE = "startDate"
private const val END_DATE = "endDate"
private const val START_POSTAL_CODE = "startPostalCode"
private const val END_POSTAL_CODE = "endPostalCode"
private const val LICENSE_PLATE = "licensePlate"
private const val START_MILEAGE = "startMileage"
private const val END_MILEAGE = "endMileage"
private const val IS_PRIVATE = "isPrivate"
private const val NOTES = "notes"
private const val IS_DRAFT = "isDraft"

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
        
    fun toJson(): JSONObject = JSONObject().apply {
        put(ID, id)
        put(START_DATE, startDate)
        put(END_DATE, endDate)
        put(START_POSTAL_CODE, startPostalCode)
        put(END_POSTAL_CODE, endPostalCode)
        put(LICENSE_PLATE, licensePlate)
        put(START_MILEAGE, startMileage)
        put(END_MILEAGE, endMileage)
        put(IS_PRIVATE, isPrivate)
        put(NOTES, notes)
        put(IS_DRAFT, isDraft)
    }
    
    companion object {
        fun fromJson(json: JSONObject): Trip = Trip(
            id = json.getLong(ID),
            startDate = json.getLong(START_DATE),
            endDate = json.getLong(END_DATE),
            startPostalCode = json.getString(START_POSTAL_CODE),
            endPostalCode = json.getString(END_POSTAL_CODE),
            licensePlate = json.getString(LICENSE_PLATE),
            startMileage = json.getDouble(START_MILEAGE),
            endMileage = json.getDouble(END_MILEAGE),
            isPrivate = json.getBoolean(IS_PRIVATE),
            notes = json.getString(NOTES),
            isDraft = json.getBoolean(IS_DRAFT),
        )
    }
}