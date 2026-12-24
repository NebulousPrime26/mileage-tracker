package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel

import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.trips.TripsViewModel

@Composable
fun TripsRoute(
    fabOnRight: Boolean,
    onAddTrip: () -> Unit,
    onEditTrip: (Trip) -> Unit,
    onStats: () -> Unit,
    onBack: () -> Unit,
    viewModel: TripsViewModel = viewModel(),
) {
    TripsScreen(
        viewModel = viewModel,
        fabOnRight = fabOnRight,
        onAddTrip = onAddTrip,
        onEditTrip = onEditTrip,
        onStats = onStats,
        onBack = onBack,
    )
}