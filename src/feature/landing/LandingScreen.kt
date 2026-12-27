package com.nebulousprime26.mileage_tracker.feature.landing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import com.nebulousprime26.mileage_tracker.core.ui.ActionListRow
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogContent

@Composable
fun LandingScreen(
    versionName: String,
    viewModel: LandingViewModel,
    onContinue: () -> Unit,
    onSettings: () -> Unit,
    busy: Boolean,
    shareError: String?,
    onBackup: () -> Unit,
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
                TextButton(onClick = viewModel::openFullChangelog) {
                    Text(
                        text = stringResource(R.string.landing_release_notes, versionName),
                        textAlign = TextAlign.Center,
                    )
                }

                AdaptiveRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    equalWidth = false,
                ) {
                    Button(
                        onClick = onContinue,
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 56.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.landing_continue))
                    }
                    FilledTonalButton(
                        onClick = onSettings,
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 56.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(ButtonDefaults.IconSize),
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text(stringResource(R.string.landing_settings))
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column {
                        ActionListRow(
                            title = stringResource(R.string.landing_share),
                            description = stringResource(R.string.share_description),
                            icon = Icons.AutoMirrored.Filled.Send,
                            enabled = !busy,
                            onClick = onShare,
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ActionListRow(
                            title = stringResource(R.string.landing_backup),
                            description = stringResource(R.string.backup_description),
                            icon = Icons.Filled.Lock,
                            enabled = !busy,
                            onClick = onBackup,
                        )
                    }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (shareError != null) {
                    Text(shareError, modifier = Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.error)
                }

            }
        }
    }

}