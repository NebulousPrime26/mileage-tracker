package com.nebulousprime26.mileage_tracker.feature.backup.ui

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.feature.backup.BackupState

@Composable
fun BackupDialogs(
    state: BackupState,
    onConfirmExport: () -> Unit,
    onCancelExport: () -> Unit,
    onSubmitImportKey: (Uri, String) -> Unit,
    onConfirmImport: () -> Unit,
    onShareCsv: (Uri) -> Unit,
    onSaveCsv: (Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    when (state) {
        is BackupState.ExportPreview -> ExportKeyDialog(
            key = state.key,
            filename = state.filename,
            onConfirm = onConfirmExport,
            onCancel = onCancelExport,
        )

        is BackupState.Exported -> ExportDoneDialog(
            filename = state.filename,
            onDismiss = onDismiss,
        )

        is BackupState.ImportAwaitingKey -> ImportKeyDialog(
            error = state.error,
            checking = state.checking,
            onConfirm = { key -> onSubmitImportKey(state.uri, key) },
            onDismiss = onDismiss,
        )

        is BackupState.ImportConfirming -> ImportConfirmDialog(
            existingCount = state.existingCount,
            backupCount = state.trips.size,
            onConfirm = onConfirmImport,
            onDismiss = onDismiss,
        )

        is BackupState.Imported -> ImportDoneDialog(
            count = state.count,
            onDismiss = onDismiss,
        )

        is BackupState.Failed -> BackupErrorDialog(
            title = state.title,
            message = state.message,
            onDismiss = onDismiss,
        )

        is BackupState.CsvReady -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.csv_share_title)) },
            text = {
                Column {
                    TextButton(onClick = { onShareCsv(state.uri) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.csv_share_to_app))
                    }
                    TextButton(onClick = { onSaveCsv(state.uri) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.csv_save_to_folder))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
            },
        )

        BackupState.CsvSaved -> AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text(stringResource(R.string.csv_saved)) },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_ok)) }
            },
        )

        BackupState.Idle,
        BackupState.Working -> Unit
    }
}
