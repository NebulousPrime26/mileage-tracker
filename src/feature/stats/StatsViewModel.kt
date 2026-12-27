package com.nebulousprime26.mileage_tracker.feature.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

import com.nebulousprime26.mileage_tracker.feature.stats.model.MonthlyStats
import com.nebulousprime26.mileage_tracker.feature.stats.model.YearlyStats
import com.nebulousprime26.mileage_tracker.data.database.TripDao
import com.nebulousprime26.mileage_tracker.data.database.DatabaseProvider

internal data class StatsSummary(
    val yearly: List<YearlyStats> = emptyList(),
    val monthly: List<MonthlyStats> = emptyList(),
)

class StatsViewModel internal constructor(app: Application, dao: TripDao) : AndroidViewModel(app) {
    constructor(app: Application) : this(app, DatabaseProvider.getInstance(app).tripDao())

    private val _filterStart = MutableStateFlow<Long?>(null)
    private val _filterEnd = MutableStateFlow<Long?>(null)

    val filterStart: StateFlow<Long?> = _filterStart
    val filterEnd: StateFlow<Long?> = _filterEnd

    fun setFilterStart(millis: Long?) { _filterStart.value = millis }
    fun setFilterEnd(millis: Long?) { _filterEnd.value = millis }
    fun clearFilters() {
        _filterStart.value = null
        _filterEnd.value = null
    }

    internal val summary: StateFlow<StatsSummary> = combine(
        dao.getAll(),
        _filterStart,
        _filterEnd,
    ) { trips, start, end ->
        StatsSummary(
            yearly = StatsCalculator.yearlyStats(trips, start, end),
            monthly = StatsCalculator.monthlyStats(trips, start, end),
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StatsSummary(),
        )
}