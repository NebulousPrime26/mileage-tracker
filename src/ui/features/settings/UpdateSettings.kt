package com.nebulousprime26.mileage_tracker.ui.features.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.update.UpdateState
import com.nebulousprime26.mileage_tracker.update.UpdateViewModel

@Composable
fun UpdateSettings(
    automaticUpdateChecks: Boolean,
    onAutomaticUpdateChecksChange: (Boolean) -> Unit,
    viewModel: UpdateViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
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

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.update_title),
            style = MaterialTheme.typography.titleMedium,
        )
        toggleSetting(
            title = stringResource(R.string.update_automatic_checks),
            explanation = stringResource(R.string.update_automatic_checks_description),
            checked = automaticUpdateChecks,
            onToggle = onAutomaticUpdateChecksChange,
        )
        when (val current = state) {
            UpdateState.Idle, UpdateState.UpToDate, is UpdateState.Failed -> {
                when (current) {
                    UpdateState.UpToDate ->
                        Text(stringResource(R.string.update_up_to_date))
                    is UpdateState.Failed ->
                        Text(
                            stringResource(R.string.update_failed, current.diagnostic),
                            color = MaterialTheme.colorScheme.error,
                        )
                    else -> Text(stringResource(R.string.update_description))
                }
                TextButton(onClick = viewModel::checkForUpdate) {
                    Text(stringResource(R.string.update_check))
                }
            }
            UpdateState.Checking -> {
                Text(stringResource(R.string.update_checking))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            is UpdateState.Available -> {
                Text(stringResource(R.string.update_available, current.release.versionName))
                if (current.release.releaseNotes.isNotBlank()) {
                    Text(current.release.releaseNotes)
                }
                TextButton(onClick = viewModel::download) {
                    Text(stringResource(R.string.update_download))
                }
            }
            is UpdateState.Downloading -> {
                val progress = (current.downloadedBytes.toDouble() /
                    current.release.sizeBytes).toFloat().coerceIn(0f, 1f)
                Text(stringResource(R.string.update_downloading, (progress * 100).toInt()))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = viewModel::cancelDownload) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
            is UpdateState.Ready -> {
                Text(stringResource(R.string.update_ready, current.update.release.versionName))
                TextButton(onClick = viewModel::install) {
                    Text(stringResource(R.string.update_install))
                }
            }
            is UpdateState.InstallPermissionRequired -> {
                Text(stringResource(R.string.update_permission_required))
                TextButton(onClick = {
                    launchExternalAction {
                        permissionLauncher.launch(viewModel.installPermissionIntent())
                    }
                }) {
                    Text(stringResource(R.string.update_allow_installation))
                }
            }
            UpdateState.Installing -> {
                Text(stringResource(R.string.update_installing))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            is UpdateState.ConfirmationRequired -> {
                Text(stringResource(R.string.update_confirm_description))
                TextButton(onClick = {
                    launchExternalAction {
                        context.startActivity(Intent(current.intent))
                    }
                }) {
                    Text(stringResource(R.string.update_confirm))
                }
            }
            UpdateState.Installed -> Text(stringResource(R.string.update_installed))
        }
    }
}
