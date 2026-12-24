package com.nebulousprime26.mileage_tracker.feature.trips.list

import com.nebulousprime26.mileage_tracker.data.database.Trip

internal data class TripFilterSpec(
    val startDateFrom: Long? = null,
    val startDateTo: Long? = null,
    val startPostalContains: String = "",
    val endPostalContains: String = "",
    val licensePlateContains: String = "",
    val minDistanceKm: Double? = null,
    val maxDistanceKm: Double? = null,
    val privateOnly: Boolean? = null,
    // Drafts are shown by default. Turning this off hides them.
    val hideDrafts: Boolean = false,
) {
    val isActive: Boolean
        get() = startDateFrom != null ||
            startDateTo != null ||
            startPostalContains.isNotBlank() ||
            endPostalContains.isNotBlank() ||
            licensePlateContains.isNotBlank() ||
            minDistanceKm != null ||
            maxDistanceKm != null ||
            privateOnly != null ||
            hideDrafts

    val activeCount: Int
        get() = listOf(
            startDateFrom != null,
            startDateTo != null,
            startPostalContains.isNotBlank(),
            endPostalContains.isNotBlank(),
            licensePlateContains.isNotBlank(),
            minDistanceKm != null,
            maxDistanceKm != null,
            privateOnly != null,
            hideDrafts,
        ).count { it }
}

internal fun List<Trip>.applyFilter(spec: TripFilterSpec): List<Trip> = filter { trip ->
    (!spec.hideDrafts || !trip.isDraft) &&
        (spec.startDateFrom == null || trip.startDate >= spec.startDateFrom) &&
        (spec.startDateTo == null || trip.startDate <= spec.startDateTo) &&
        (spec.startPostalContains.isBlank() ||
            trip.startPostalCode.contains(spec.startPostalContains, ignoreCase = true)) &&
        (spec.endPostalContains.isBlank() ||
            trip.endPostalCode.contains(spec.endPostalContains, ignoreCase = true)) &&
        (spec.licensePlateContains.isBlank() ||
            trip.licensePlate.contains(spec.licensePlateContains, ignoreCase = true)) &&
        (spec.minDistanceKm == null || trip.distance >= spec.minDistanceKm) &&
        (spec.maxDistanceKm == null || trip.distance <= spec.maxDistanceKm) &&
        (spec.privateOnly == null || trip.isPrivate == spec.privateOnly)
}
