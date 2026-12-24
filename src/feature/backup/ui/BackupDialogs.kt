package com.nebulousprime26.mileage_tracker.feature.backup.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import com.nebulousprime26.mileage_tracker.feature.backup.BackupState

@Composable
fun BackupDialogs(
    state: BackupState,
    onConfirmExport: () -> Unit,
    onCancelExport: () -> Unit,
    onSubmitImportKey: (Uri, String) -> Unit,
    onConfirmImport: () -> Unit,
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
            onConfirm = { key -> onSubmitImportKey(state.uri, key) },
            onDismiss = onDismiss,
        )

        is BackupState.ImportConfirming -> ImportConfirmDialog(
            onConfirm = onConfirmImport,
            onDismiss = onDismiss,
        )

        is BackupState.Imported -> ImportDoneDialog(
            count = state.count,
            onDismiss = onDismiss,
        )

        is BackupState.Failed -> BackupErrorDialog(
            message = state.message,
            onDismiss = onDismiss,
        )

        BackupState.Idle,
        BackupState.Working -> Unit
    }
}
