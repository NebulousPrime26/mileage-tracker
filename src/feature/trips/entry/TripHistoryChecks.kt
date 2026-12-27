package com.nebulousprime26.mileage_tracker.feature.trips.entry

import com.nebulousprime26.mileage_tracker.data.database.Trip

internal data class TripHistoryChecks(
    val conflictingTrip: Trip?,
    val earlierTrip: Trip?,
    val laterTrip: Trip?,
)

internal fun checkTripHistory(
    trips: List<Trip>,
    editingId: Long?,
    startDate: Long,
    startMileage: Double?,
    endMileage: Double?,
): TripHistoryChecks {
    val others = trips.asSequence().filter { it.id != editingId }
    val conflict = if (startMileage == null || endMileage == null || endMileage < startMileage) {
        null
    } else {
        others.firstOrNull { startMileage < it.endMileage && it.startMileage < endMileage }
    }
    val earlier = if (startMileage == null) null else
        others.filter { it.startDate < startDate }.maxByOrNull { it.endMileage }
    val later = if (endMileage == null) null else
        others.filter { it.startDate > startDate }.minByOrNull { it.startMileage }
    return TripHistoryChecks(conflict, earlier, later)
}
