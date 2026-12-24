package com.nebulousprime26.mileage_tracker.feature.landing

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.feature.backup.ui.BackupErrorDialog
import com.nebulousprime26.mileage_tracker.feature.backup.ui.ExportDoneDialog
import com.nebulousprime26.mileage_tracker.feature.backup.ui.ExportKeyDialog
import com.nebulousprime26.mileage_tracker.feature.backup.ui.ImportConfirmDialog
import com.nebulousprime26.mileage_tracker.feature.backup.ui.ImportDoneDialog
import com.nebulousprime26.mileage_tracker.feature.backup.ui.ImportKeyDialog

import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogContent

@Composable
fun LandingScreen(
    versionName: String,
    viewModel: LandingViewModel,
    onContinue: () -> Unit,
    onSettings: () -> Unit,
) {
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val shareUri by viewModel.shareUri.collectAsStateWithLifecycle()
    val busy = backupState is LandingViewModel.BackupState.Working
    val context = LocalContext.current
    val changelogState by viewModel.changelog.collectAsStateWithLifecycle()

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::beginImport) }

    // Hand a freshly prepared CSV to the system share sheet, then clear
    // the pending URI so the effect doesn't fire again.
    LaunchedEffect(shareUri) {
        val uri = shareUri ?: return@LaunchedEffect
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
        viewModel.clearShareUri()
    }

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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.changelog_title),
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.weight(1f),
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
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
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

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { importPicker.launch(arrayOf("*/*")) },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.landing_import))
                    }
                    OutlinedButton(
                        onClick = viewModel::exportTrips,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.landing_export))
                    }
                    OutlinedButton(
                        onClick = viewModel::shareTripsAsCsv,
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.landing_share))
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
            }

            Text(
                text = stringResource(R.string.version_format, versionName),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp),
            )
        }
    }

    BackupDialogs(state = backupState, viewModel = viewModel)
}

/**
 * Renders whichever backup dialog matches the current state. Extracted
 * from [LandingScreen] so the screen's body reads as one thing — the
 * layout — and the state-to-dialog mapping lives on its own.
 */
@Composable
private fun BackupDialogs(
    state: LandingViewModel.BackupState,
    viewModel: LandingViewModel,
) {
    when (state) {
        is LandingViewModel.BackupState.ExportPreview -> ExportKeyDialog(
            key = state.key,
            filename = state.filename,
            onConfirm = viewModel::confirmExport,
            onCancel = viewModel::cancelExport,
        )

        is LandingViewModel.BackupState.Exported -> ExportDoneDialog(
            filename = state.filename,
            onDismiss = viewModel::dismissBackupState,
        )

        is LandingViewModel.BackupState.ImportAwaitingKey -> ImportKeyDialog(
            onConfirm = { key -> viewModel.submitImportKey(state.uri, key) },
            onDismiss = viewModel::dismissBackupState,
        )

        is LandingViewModel.BackupState.ImportConfirming -> ImportConfirmDialog(
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::dismissBackupState,
        )

        is LandingViewModel.BackupState.Imported -> ImportDoneDialog(
            count = state.count,
            onDismiss = viewModel::dismissBackupState,
        )

        is LandingViewModel.BackupState.Failed -> BackupErrorDialog(
            message = state.message,
            onDismiss = viewModel::dismissBackupState,
        )

        LandingViewModel.BackupState.Idle,
        LandingViewModel.BackupState.Working -> Unit
    }
}