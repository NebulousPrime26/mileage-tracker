// src/main/java/com/nebulousprime26/mileage_tracker/ui/features/tripentry/TripEntryRoute.kt
package com.nebulousprime26.mileage_tracker.ui.features.tripentry

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.ui.features.settings.SettingsViewModel
import com.nebulousprime26.mileage_tracker.ui.features.trips.TripsViewModel

@Composable
fun TripEntryRoute(
    existingTrip: Trip?,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    tripsViewModel: TripsViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
) {
    val trips by tripsViewModel.trips.collectAsStateWithLifecycle()
    val maxEndMileage by tripsViewModel.maxEndMileage.collectAsStateWithLifecycle()
    val lastEndPostalCode by tripsViewModel.lastEndPostalCode.collectAsStateWithLifecycle()
    val lastStartPostalCode by tripsViewModel.lastStartPostalCode.collectAsStateWithLifecycle()
    val lastLicensePlate by tripsViewModel.lastLicensePlate.collectAsStateWithLifecycle()

    val postalFirst by settingsViewModel.postalFirst.collectAsStateWithLifecycle()
    val draftLeft by settingsViewModel.draftLeft.collectAsStateWithLifecycle()
    val roundTripAssumption by settingsViewModel.roundTripAssumption.collectAsStateWithLifecycle()
    val autoFillEndTime by settingsViewModel.autoFillEndTime.collectAsStateWithLifecycle()
    val allowSpacesInPostal by settingsViewModel.allowSpacesInPostal.collectAsStateWithLifecycle()

    TripEntryScreen(
        existingTrip = existingTrip,
        existingTrips = trips,
        defaultStartMileage = maxEndMileage,
        defaultStartPostalCode = lastEndPostalCode,
        // Return-leg prefill only when the user hasn't opted out.
        defaultEndPostalCode = if (roundTripAssumption) lastStartPostalCode else null,
        defaultLicensePlate = lastLicensePlate,
        postalFirst = postalFirst,
        draftLeft = draftLeft,
        autoFillEndTime = autoFillEndTime,
        allowSpacesInPostal = allowSpacesInPostal,
        onSave = { trip ->
            if (existingTrip == null) tripsViewModel.addTrip(trip)
            else tripsViewModel.updateTrip(trip)
            onDone()
        },
        onCancel = onCancel,
    )
}