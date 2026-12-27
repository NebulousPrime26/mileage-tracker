package com.nebulousprime26.mileage_tracker.feature.landing

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.feature.backup.BackupState
import com.nebulousprime26.mileage_tracker.feature.backup.BackupViewModel
import com.nebulousprime26.mileage_tracker.feature.backup.ui.BackupDialogs

@Composable
fun LandingRoute(
    versionName: String,
    viewModel: LandingViewModel = viewModel(),
    backupViewModel: BackupViewModel = viewModel(),
    onContinue: () -> Unit,
    onSettings: () -> Unit,
) {
    val backupState by backupViewModel.backupState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(backupViewModel::beginImport) }

    var pendingCsv by rememberSaveable { mutableStateOf<Uri?>(null) }
    val savePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { destination ->
        if (destination != null) backupViewModel.saveCsvToDocument(pendingCsv, destination)
        pendingCsv = null
    }

    LandingScreen(
        versionName = versionName,
        viewModel = viewModel,
        onContinue = onContinue,
        onSettings = onSettings,
        busy = backupState is BackupState.Working,
        onImport = { importPicker.launch(arrayOf("*/*")) },
        onExport = backupViewModel::exportTrips,
        onShare = backupViewModel::shareTripsAsCsv,
    )

    BackupDialogs(
        state = backupState,
        onConfirmExport = backupViewModel::confirmExport,
        onCancelExport = backupViewModel::cancelExport,
        onSubmitImportKey = backupViewModel::submitImportKey,
        onConfirmImport = backupViewModel::confirmImport,
        onShareCsv = { uri ->
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                context.startActivity(Intent.createChooser(intent, null))
                backupViewModel.dismissBackupState()
            } catch (e: ActivityNotFoundException) {
                backupViewModel.csvFailed(R.string.csv_error_no_share_app)
            }
        },
        onSaveCsv = { uri ->
            pendingCsv = uri
            try {
                savePicker.launch(uri.lastPathSegment ?: "mileage-trips.csv")
                backupViewModel.dismissBackupState()
            } catch (e: ActivityNotFoundException) {
                pendingCsv = null
                backupViewModel.csvFailed(R.string.csv_error_no_picker)
            }
        },
        onDismiss = backupViewModel::dismissBackupState,
    )
}