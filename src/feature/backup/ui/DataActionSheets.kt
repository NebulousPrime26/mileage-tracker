package com.nebulousprime26.mileage_tracker.feature.backup.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.ActionListRow

@Composable
internal fun ShareSheet(onShare: () -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    DataActionSheet(stringResource(R.string.csv_share_title), onDismiss) {
        ActionListRow(stringResource(R.string.csv_save_to_folder), stringResource(R.string.csv_folder_description),
            Icons.AutoMirrored.Filled.List, onSave)
        ActionListRow(stringResource(R.string.csv_share_to_app), stringResource(R.string.csv_app_description),
            Icons.AutoMirrored.Filled.Send, onShare)
    }
}

@Composable
internal fun BackupSheet(onCreate: () -> Unit, onRestore: () -> Unit, onDismiss: () -> Unit) {
    DataActionSheet(stringResource(R.string.landing_backup), onDismiss) {
        ActionListRow(stringResource(R.string.create_backup), stringResource(R.string.create_backup_description),
            Icons.Filled.Add, onCreate)
        ActionListRow(stringResource(R.string.restore_backup), stringResource(R.string.restore_backup_description),
            Icons.Filled.Refresh, onRestore)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DataActionSheet(title: String, onDismiss: () -> Unit, actions: @Composable () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            Text(
                title,
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                style = MaterialTheme.typography.headlineSmall,
            )
            actions()
        }
    }
}
