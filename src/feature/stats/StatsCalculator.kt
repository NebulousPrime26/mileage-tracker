package com.nebulousprime26.mileage_tracker.feature.stats

import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.stats.model.MonthlyStats
import com.nebulousprime26.mileage_tracker.feature.stats.model.YearlyStats
import java.util.Calendar

internal object StatsCalculator {
    fun yearlyStats(
        trips: List<Trip>,
        start: Long? = null,
        end: Long? = null,
    ): List<YearlyStats> = trips
        .filter { trip ->
            (start == null || trip.startDate >= start) &&
            (end == null || trip.startDate <= end)
        }
        .groupBy { trip ->
            Calendar.getInstance().apply { timeInMillis = trip.startDate }
                .get(Calendar.YEAR)
        }
        .map { (year, yearTrips) ->
            val privateTrips = yearTrips.filter { it.isPrivate }
            val businessTrips = yearTrips.filter { !it.isPrivate }
            YearlyStats(
                year = year,
                privateMileage = privateTrips.sumOf { it.distance },
                businessMileage = businessTrips.sumOf { it.distance },
                privateDurationMillis = privateTrips.sumOf { it.durationMillis },
                businessDurationMillis = businessTrips.sumOf { it.durationMillis },
                privateTripCount = privateTrips.size,
                businessTripCount = businessTrips.size,
            )
        }
        .sortedBy { it.year }

    fun monthlyStats(
        trips: List<Trip>,
        start: Long? = null,
        end: Long? = null,
    ): List<MonthlyStats> = trips
        .filter { trip ->
            (start == null || trip.startDate >= start) &&
            (end == null || trip.startDate <= end)
        }
        .groupBy { trip ->
            val cal = Calendar.getInstance().apply { timeInMillis = trip.startDate }
            cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        }
        .map { (key, monthTrips) ->
            val privateTrips = monthTrips.filter { it.isPrivate }
            val businessTrips = monthTrips.filter { !it.isPrivate }
            MonthlyStats(
                year = key.first,
                month = key.second,
                privateMileage = privateTrips.sumOf { it.distance },
                businessMileage = businessTrips.sumOf { it.distance },
                privateDurationMillis = privateTrips.sumOf { it.durationMillis },
                businessDurationMillis = businessTrips.sumOf { it.durationMillis },
                privateTripCount = privateTrips.size,
                businessTripCount = businessTrips.size,
            )
        }
        .sortedWith(compareBy({ it.year }, { it.month }))

    fun cumulativeMileage(monthlyStats: List<MonthlyStats>): List<MonthlyStats> {
        var runningPrivate = 0.0
        var runningBusiness = 0.0
        return monthlyStats.map { m ->
            runningPrivate += m.privateMileage
            runningBusiness += m.businessMileage
            m.copy(
                privateMileage = runningPrivate,
                businessMileage = runningBusiness,
            )
        }
    }
}
