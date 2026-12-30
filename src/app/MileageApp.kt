package com.nebulousprime26.mileage_tracker.app

import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.app.theme.AppTheme
import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.feature.landing.LandingRoute
import com.nebulousprime26.mileage_tracker.feature.settings.SettingsRoute
import com.nebulousprime26.mileage_tracker.feature.settings.SettingsViewModel
import com.nebulousprime26.mileage_tracker.feature.stats.StatsRoute
import com.nebulousprime26.mileage_tracker.feature.trips.entry.TripEntryRoute
import com.nebulousprime26.mileage_tracker.feature.trips.list.TripsRoute
import com.nebulousprime26.mileage_tracker.feature.update.AppUpdateDialog
import com.nebulousprime26.mileage_tracker.feature.update.LandingUpdateButton
import com.nebulousprime26.mileage_tracker.feature.update.UpdateViewModel

@Composable
fun MileageApp(
    versionName: String,
    settingsVm: SettingsViewModel = viewModel(),
    updateVm: UpdateViewModel = viewModel(),
) {
    val theme by settingsVm.theme.collectAsStateWithLifecycle()
    val appLanguage by settingsVm.appLanguage.collectAsStateWithLifecycle()
    val startupUpdate by updateVm.startupUpdate.collectAsStateWithLifecycle()

    LaunchedEffect(updateVm) {
        updateVm.checkForUpdateOnStartup()
    }

    LaunchedEffect(appLanguage) {
        val target = appLanguage.tag
        val current = AppCompatDelegate.getApplicationLocales()
            .toLanguageTags()
            .takeIf { it.isNotEmpty() }
        if (target != current) {
            AppCompatDelegate.setApplicationLocales(
                if (target == null) LocaleListCompat.getEmptyLocaleList()
                else LocaleListCompat.forLanguageTags(target),
            )
        }
    }

    AppTheme(theme = theme) {
        var screen by remember { mutableStateOf(Screen.Landing) }
        var editingTrip by remember { mutableStateOf<Trip?>(null) }
        var showUpdates by rememberSaveable { mutableStateOf(false) }
        val tripListState = rememberSaveableStateHolder()

        startupUpdate?.let { release ->
            AlertDialog(
                onDismissRequest = updateVm::dismissStartupUpdate,
                title = { Text(stringResource(R.string.update_title)) },
                text = {
                    Text(stringResource(R.string.update_available, release.versionName))
                },
                confirmButton = {
                    TextButton(onClick = {
                        updateVm.dismissStartupUpdate()
                        showUpdates = true
                    }) {
                        Text(stringResource(R.string.update_view))
                    }
                },
                dismissButton = {
                    TextButton(onClick = updateVm::dismissStartupUpdate) {
                        Text(stringResource(R.string.update_later))
                    }
                },
            )
        }

        if (showUpdates) {
            AppUpdateDialog(viewModel = updateVm, onDismiss = {
                updateVm.discardPendingDownload()
                showUpdates = false
            })
        }

        BackHandler(enabled = screen != Screen.Landing) {
            when (screen) {
                Screen.Entry -> {
                    editingTrip = null
                    screen = Screen.Trips
                }
                Screen.Stats -> {
                    screen = Screen.Trips
                }
                Screen.Settings -> {
                    screen = Screen.Landing
                }
                Screen.Trips -> {
                    screen = Screen.Landing
                }
                Screen.Landing -> { /* unreachable, enabled = false */ }
            }
        }

        when (screen) {
            Screen.Landing -> LandingRoute(
                versionName = versionName,
                onContinue = {
                    tripListState.removeState(Screen.Trips.name)
                    screen = Screen.Trips
                },
                onSettings = { screen = Screen.Settings },
                updateAction = { enabled ->
                    LandingUpdateButton(updateVm, enabled, onOpen = { showUpdates = true })
                },
            )

            Screen.Trips -> tripListState.SaveableStateProvider(Screen.Trips.name) {
                val fabOnRight by settingsVm.fabOnRight.collectAsStateWithLifecycle()
                TripsRoute(
                    fabOnRight = fabOnRight,
                    onAddTrip = {
                        editingTrip = null
                        screen = Screen.Entry
                    },
                    onEditTrip = { trip ->
                        editingTrip = trip
                        screen = Screen.Entry
                    },
                    onStats = { screen = Screen.Stats },
                    onBack = { screen = Screen.Landing },
                )
            }

            Screen.Stats -> StatsRoute(onBack = { screen = Screen.Trips })

            Screen.Settings -> SettingsRoute(
                viewModel = settingsVm,
                onBack = { screen = Screen.Landing },
            )

            Screen.Entry -> {
                val postalFirst by settingsVm.postalFirst.collectAsStateWithLifecycle()
                val draftLeft by settingsVm.draftLeft.collectAsStateWithLifecycle()
                val roundTripAssumption by settingsVm.roundTripAssumption.collectAsStateWithLifecycle()
                val autoFillEndTime by settingsVm.autoFillEndTime.collectAsStateWithLifecycle()
                val allowSpacesInPostal by settingsVm.allowSpacesInPostal.collectAsStateWithLifecycle()
                TripEntryRoute(
                    existingTrip = editingTrip,
                    postalFirst = postalFirst,
                    draftLeft = draftLeft,
                    roundTripAssumption = roundTripAssumption,
                    autoFillEndTime = autoFillEndTime,
                    allowSpacesInPostal = allowSpacesInPostal,
                    onDone = {
                        editingTrip = null
                        screen = Screen.Trips
                    },
                    onCancel = {
                        editingTrip = null
                        screen = Screen.Trips
                    },
                )
            }
        }
    }
}
