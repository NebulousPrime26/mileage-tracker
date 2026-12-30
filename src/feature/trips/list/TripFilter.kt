package com.nebulousprime26.mileage_tracker.feature.trips.list

import com.nebulousprime26.mileage_tracker.data.database.Trip
import java.time.YearMonth
import java.time.ZoneId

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
) : java.io.Serializable {
    val activeCount = booleanArrayOf(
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

    val isActive: Boolean get() = activeCount != 0
}

internal fun List<Trip>.applyFilter(spec: TripFilterSpec): List<Trip> =
    if (!spec.isActive) this else filter { it.matches(spec) }

internal fun Trip.matches(spec: TripFilterSpec): Boolean =
    (!spec.hideDrafts || !isDraft) &&
        (spec.startDateFrom == null || startDate >= spec.startDateFrom) &&
        (spec.startDateTo == null || startDate <= spec.startDateTo) &&
        (spec.startPostalContains.isBlank() ||
            startPostalCode.contains(spec.startPostalContains, ignoreCase = true)) &&
        (spec.endPostalContains.isBlank() ||
            endPostalCode.contains(spec.endPostalContains, ignoreCase = true)) &&
        (spec.licensePlateContains.isBlank() ||
            licensePlate.contains(spec.licensePlateContains, ignoreCase = true)) &&
        (spec.minDistanceKm == null || distance >= spec.minDistanceKm) &&
        (spec.maxDistanceKm == null || distance <= spec.maxDistanceKm) &&
        (spec.privateOnly == null || isPrivate == spec.privateOnly)

internal fun YearMonth.millisRange(zone: ZoneId): LongRange {
    val start = atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val next = plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return start until next
}
