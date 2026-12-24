package com.nebulousprime26.mileage_tracker.app

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.app.theme.AppTheme
import com.nebulousprime26.mileage_tracker.feature.settings.SettingsViewModel
import com.nebulousprime26.mileage_tracker.feature.settings.SettingsRoute
import com.nebulousprime26.mileage_tracker.feature.landing.LandingRoute
import com.nebulousprime26.mileage_tracker.feature.stats.StatsRoute
import com.nebulousprime26.mileage_tracker.feature.trips.entry.TripEntryRoute
import com.nebulousprime26.mileage_tracker.feature.trips.list.TripsRoute
import com.nebulousprime26.mileage_tracker.feature.update.UpdateViewModel

private enum class Screen { Landing, Trips, Entry, Stats, Settings }

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Only settings that wrap the entire UI belong here.
            // Trip data and per-screen settings are owned by the feature
            // route that consumes them (TripsRoute, TripEntryRoute, …).
            val settingsVm: SettingsViewModel = viewModel()
            val theme by settingsVm.theme.collectAsStateWithLifecycle()
            val appLanguage by settingsVm.appLanguage.collectAsStateWithLifecycle()
            val updateVm: UpdateViewModel = viewModel()
            val startupUpdate by updateVm.startupUpdate.collectAsStateWithLifecycle()

            LaunchedEffect(updateVm) {
                updateVm.checkForUpdateOnStartup()
            }

            // Read the version once from the installed APK's manifest.
            val versionName = remember { readVersionName() }

            // React to language changes: when the preference shifts, ask
            // AppCompat to apply the new locale. This causes a
            // configuration change, which recreates the activity.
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
                // Pure navigation state — not ViewModel state.
                var screen by remember { mutableStateOf(Screen.Landing) }
                var editingTrip by remember { mutableStateOf<Trip?>(null) }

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
                                screen = Screen.Settings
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
                        onContinue = { screen = Screen.Trips },
                        onSettings = { screen = Screen.Settings },
                    )

                    Screen.Trips -> TripsRoute(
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

                    Screen.Stats -> StatsRoute(onBack = { screen = Screen.Trips })

                    Screen.Settings -> SettingsRoute(onBack = { screen = Screen.Landing })

                    Screen.Entry -> TripEntryRoute(
                        existingTrip = editingTrip,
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

    /**
     * Reads the app's versionName from its own manifest. Returns
     * "unknown" if the manifest doesn't declare one or the lookup fails,
     * so the UI always has something to show.
     */
    private fun readVersionName(): String {
        return try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
        } catch (_: Exception) {
            "unknown"
        }
    }
}