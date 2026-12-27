package com.nebulousprime26.mileage_tracker.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.SettingToggle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val fabOnRight by viewModel.fabOnRight.collectAsStateWithLifecycle()
    val theme by viewModel.theme.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val postalFirst by viewModel.postalFirst.collectAsStateWithLifecycle()
    val draftLeft by viewModel.draftLeft.collectAsStateWithLifecycle()
    val roundTripAssumption by viewModel.roundTripAssumption.collectAsStateWithLifecycle()
    val autoFillEndTime by viewModel.autoFillEndTime.collectAsStateWithLifecycle()
    val allowSpacesInPostal by viewModel.allowSpacesInPostal.collectAsStateWithLifecycle()
    val automaticUpdateChecks by viewModel.automaticUpdateChecks.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.common_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = stringResource(R.string.update_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                SettingToggle(
                    title = stringResource(R.string.update_automatic_checks),
                    explanation = null,
                    checked = automaticUpdateChecks,
                    onToggle = viewModel::setAutomaticUpdateChecks,
                )
            }

            HorizontalDivider()

            // ── Appearance ───────────────────────────────────────────
            Text(
                text = stringResource(R.string.settings_section_appearance),
                style = MaterialTheme.typography.titleMedium,
            )

            themeSelector(
                selected = theme,
                onSelect = { viewModel.setTheme(it) },
            )

            HorizontalDivider()

            // ── Language ─────────────────────────────────────────────
            Text(
                text = stringResource(R.string.settings_section_language),
                style = MaterialTheme.typography.titleMedium,
            )

            languageSelector(
                selected = appLanguage,
                onSelect = { viewModel.setAppLanguage(it) },
            )

            HorizontalDivider()

            // ── Positions ────────────────────────────────────────────
            Text(
                text = stringResource(R.string.settings_section_positions),
                style = MaterialTheme.typography.titleMedium,
            )

            positionSetting(
                title = stringResource(R.string.settings_add_trip_button),
                explanation = stringResource(R.string.settings_add_trip_button_desc),
                isRight = fabOnRight,
                onToggle = { viewModel.setFabOnRight(it) },
            )

            positionSetting(
                title = stringResource(R.string.settings_postal_group),
                explanation = stringResource(R.string.settings_postal_group_desc),
                isRight = !postalFirst,
                onToggle = { viewModel.setPostalFirst(!it) },
            )

            positionSetting(
                title = stringResource(R.string.settings_draft_button),
                explanation = stringResource(R.string.settings_draft_button_desc),
                isRight = !draftLeft,
                onToggle = { viewModel.setDraftLeft(!it) },
            )

            HorizontalDivider()

            // ── Behaviour ────────────────────────────────────────────
            Text(
                text = stringResource(R.string.settings_section_behaviour),
                style = MaterialTheme.typography.titleMedium,
            )

            SettingToggle(
                title = stringResource(R.string.settings_round_trips),
                explanation = stringResource(R.string.settings_round_trips_desc),
                checked = roundTripAssumption,
                onToggle = { viewModel.setRoundTripAssumption(it) },
            )

            SettingToggle(
                title = stringResource(R.string.settings_auto_fill_end_time),
                explanation = stringResource(R.string.settings_auto_fill_end_time_desc),
                checked = autoFillEndTime,
                onToggle = { viewModel.setAutoFillEndTime(it) },
            )

            SettingToggle(
                title = stringResource(R.string.settings_allow_spaces),
                explanation = null,
                checked = allowSpacesInPostal,
                onToggle = { viewModel.setAllowSpacesInPostal(it) },
            )

        }
    }
}
