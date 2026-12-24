package com.nebulousprime26.mileage_tracker.feature.stats.model

/** Aggregated mileage and duration for a single calendar year. */
data class YearlyStats(
    val year: Int,
    val privateMileage: Double,
    val businessMileage: Double,
    val privateDurationMillis: Long,
    val businessDurationMillis: Long,
    val privateTripCount: Int,
    val businessTripCount: Int,
) {
    val totalMileage: Double get() = privateMileage + businessMileage
    val totalDurationMillis: Long get() = privateDurationMillis + businessDurationMillis

    val privateAverageDurationMillis: Long
        get() = if (privateTripCount > 0) privateDurationMillis / privateTripCount else 0L
    val businessAverageDurationMillis: Long
        get() = if (businessTripCount > 0) businessDurationMillis / businessTripCount else 0L
    val totalAverageDurationMillis: Long
        get() {
            val totalCount = privateTripCount + businessTripCount
            return if (totalCount > 0) totalDurationMillis / totalCount else 0L
        }
}
