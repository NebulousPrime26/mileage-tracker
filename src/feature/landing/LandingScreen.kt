package com.nebulousprime26.mileage_tracker.feature.landing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogContent

@Composable
fun LandingScreen(
    versionName: String,
    viewModel: LandingViewModel,
    onContinue: () -> Unit,
    onSettings: () -> Unit,
    busy: Boolean,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
) {
    val changelogState by viewModel.changelog.collectAsStateWithLifecycle()

    // Shows every release newer than the last one the user dismissed.
    if (changelogState.showPopup) {
        AlertDialog(
            onDismissRequest = viewModel::dismissChangelog,
            title = { Text(stringResource(R.string.changelog_title)) },
            text = {
                ChangelogContent(
                    releases = changelogState.newReleases,
                    modifier = Modifier.heightIn(max = 420.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissChangelog) {
                    Text(stringResource(R.string.changelog_dismiss))
                }
            },
        )
    }

    if (changelogState.showFullChangelog) {
        Dialog(
            onDismissRequest = viewModel::closeFullChangelog,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                ) {
                    AdaptiveRow(modifier = Modifier.fillMaxWidth(), equalWidth = false) {
                        Text(
                            text = stringResource(R.string.changelog_title),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        TextButton(onClick = viewModel::closeFullChangelog) {
                            Text(stringResource(R.string.changelog_close))
                        }
                    }
                    ChangelogContent(
                        releases = changelogState.allReleases,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                )

                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                ) {
                    Text(stringResource(R.string.landing_continue))
                }

                OutlinedButton(
                    onClick = onSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text(stringResource(R.string.landing_settings))
                }

                AdaptiveRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    OutlinedButton(
                        onClick = onImport,
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.landing_import), textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = onExport,
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.landing_export), textAlign = TextAlign.Center)
                    }
                    OutlinedButton(
                        onClick = onShare,
                        enabled = !busy,
                    ) {
                        Text(stringResource(R.string.landing_share), textAlign = TextAlign.Center)
                    }
                }

                TextButton(
                    onClick = viewModel::openFullChangelog,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                ) {
                    Text(stringResource(R.string.changelog_button))
                }
                Text(
                    text = stringResource(R.string.version_format, versionName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
    }

}