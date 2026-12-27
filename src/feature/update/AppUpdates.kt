package com.nebulousprime26.mileage_tracker.feature.update

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.data.preferences.AppLanguage
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogRelease
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogReleaseBlock

@Composable
internal fun LandingUpdateButton(
    viewModel: UpdateViewModel,
    enabled: Boolean,
    onOpen: () -> Unit,
) {
    OutlinedButton(
        enabled = enabled,
        onClick = {
            if (viewModel.state.value.startsNewCheck) viewModel.checkForUpdate()
            onOpen()
        },
    ) {
        Text(stringResource(R.string.update_check))
    }
}

private val UpdateState.startsNewCheck: Boolean
    get() = this == UpdateState.Idle || this == UpdateState.UpToDate ||
        this == UpdateState.NoInternet || this == UpdateState.CheckFailed

@Composable
internal fun AppUpdateDialog(viewModel: UpdateViewModel, onDismiss: () -> Unit) {
    val current = viewModel.state.collectAsStateWithLifecycle().value
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onInstallPermissionResult()
    }

    fun launchExternalAction(action: () -> Unit) {
        try {
            action()
        } catch (e: ActivityNotFoundException) {
            viewModel.onExternalActionFailed(e)
        } catch (e: SecurityException) {
            viewModel.onExternalActionFailed(e)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.update_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (current) {
                    UpdateState.Idle -> Unit
                    UpdateState.Checking -> {
                        Text(stringResource(R.string.update_checking))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    UpdateState.UpToDate ->
                        Text(stringResource(R.string.update_up_to_date))
                    UpdateState.NoInternet ->
                        Text(stringResource(R.string.update_no_internet), color = MaterialTheme.colorScheme.error)
                    UpdateState.CheckFailed ->
                        Text(stringResource(R.string.update_check_failed), color = MaterialTheme.colorScheme.error)
                    is UpdateState.Available -> {
                        Text(stringResource(R.string.update_available, current.release.versionName))
                        UpdateReleaseNotes(viewModel, current.release)
                    }

                    is UpdateState.Downloading -> {
                        val progress = (current.downloadedBytes.toDouble() /
                            current.release.sizeBytes).toFloat().coerceIn(0f, 1f)
                        Text(stringResource(R.string.update_downloading, (progress * 100).toInt()))
                        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateState.Ready ->
                        Text(stringResource(R.string.update_ready, current.update.release.versionName))
                    is UpdateState.InstallPermissionRequired -> Text(stringResource(R.string.update_permission_required))
                    is UpdateState.Discarding -> Text(stringResource(R.string.update_discarding))
                    is UpdateState.DiscardFailed ->
                        Text(stringResource(R.string.update_discard_failed), color = MaterialTheme.colorScheme.error)
                    UpdateState.Installing -> {
                        Text(stringResource(R.string.update_installing))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    is UpdateState.ConfirmationRequired -> Text(stringResource(R.string.update_confirm_description))
                    UpdateState.Installed -> Text(stringResource(R.string.update_installed))
                    is UpdateState.Failed ->
                        Text(
                            stringResource(R.string.update_failed, current.diagnostic),
                            color = MaterialTheme.colorScheme.error,
                        )
                }
            }
        },
        confirmButton = {
            when (current) {
                UpdateState.NoInternet, UpdateState.CheckFailed -> TextButton(onClick = viewModel::checkForUpdate) {
                    Text(stringResource(R.string.update_retry))
                }
                UpdateState.Idle, is UpdateState.Failed -> TextButton(onClick = viewModel::checkForUpdate) {
                    Text(stringResource(R.string.update_check))
                }
                is UpdateState.Available -> TextButton(onClick = viewModel::download) {
                    Text(stringResource(R.string.update_download))
                }
                is UpdateState.Downloading -> TextButton(onClick = viewModel::cancelDownload) {
                    Text(stringResource(R.string.update_cancel_download))
                }
                is UpdateState.Ready -> TextButton(onClick = viewModel::install) {
                    Text(stringResource(R.string.update_install))
                }
                is UpdateState.DiscardFailed -> TextButton(onClick = viewModel::discardPendingDownload) {
                    Text(stringResource(R.string.update_retry))
                }
                is UpdateState.InstallPermissionRequired -> TextButton(onClick = {
                    launchExternalAction { permissionLauncher.launch(viewModel.installPermissionIntent()) }
                }) { Text(stringResource(R.string.update_allow_installation)) }
                is UpdateState.ConfirmationRequired -> TextButton(onClick = {
                    launchExternalAction { context.startActivity(Intent(current.intent)) }
                }) { Text(stringResource(R.string.update_confirm)) }
                UpdateState.Checking, UpdateState.UpToDate, is UpdateState.Discarding,
                UpdateState.Installing, UpdateState.Installed -> Unit
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                val label = if (current.downloadToDiscard != null) R.string.update_discard_close else R.string.common_close
                Text(stringResource(label))
            }
        },
    )
}

private val notesLanguages = AppLanguage.entries.mapNotNull { it.tag }.toTypedArray()

@Composable
private fun UpdateReleaseNotes(viewModel: UpdateViewModel, release: UpdateRelease) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current).getFirstMatch(notesLanguages)
    val language = locale?.language?.takeIf { it in notesLanguages } ?: "en"
    key(release, language) {
        val notes = produceState<Result<ChangelogRelease>?>(null) {
            value = viewModel.loadReleaseNotes(release, language)
        }.value
        when {
            notes == null -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            notes.isSuccess -> ChangelogReleaseBlock(notes.getOrThrow())
            else -> Text(stringResource(R.string.update_notes_unavailable))
        }
    }
}
