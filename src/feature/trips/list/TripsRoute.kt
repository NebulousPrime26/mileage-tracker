package com.nebulousprime26.mileage_tracker.feature.trips.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.settings.SettingsViewModel
import com.nebulousprime26.mileage_tracker.feature.trips.TripsViewModel

@Composable
fun TripsRoute(
    onAddTrip: () -> Unit,
    onEditTrip: (Trip) -> Unit,
    onStats: () -> Unit,
    onBack: () -> Unit,
    viewModel: TripsViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val fabOnRight by settingsViewModel.fabOnRight.collectAsStateWithLifecycle()

    TripsScreen(
        viewModel = viewModel,
        fabOnRight = fabOnRight,
        onAddTrip = onAddTrip,
        onEditTrip = onEditTrip,
        onStats = onStats,
        onBack = onBack,
    )
}