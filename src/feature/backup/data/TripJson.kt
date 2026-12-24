package com.nebulousprime26.mileage_tracker.feature.backup.data

import org.json.JSONObject

import com.nebulousprime26.mileage_tracker.data.database.Trip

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

fun Trip.toJson(): JSONObject = JSONObject().apply {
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

fun JSONObject.toTrip(): Trip = Trip(
    id = getLong(ID),
    startDate = getLong(START_DATE),
    endDate = getLong(END_DATE),
    startPostalCode = getString(START_POSTAL_CODE),
    endPostalCode = getString(END_POSTAL_CODE),
    licensePlate = getString(LICENSE_PLATE),
    startMileage = getDouble(START_MILEAGE),
    endMileage = getDouble(END_MILEAGE),
    isPrivate = getBoolean(IS_PRIVATE),
    notes = getString(NOTES),
    isDraft = getBoolean(IS_DRAFT),
)