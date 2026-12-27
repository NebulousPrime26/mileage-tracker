package com.nebulousprime26.mileage_tracker.feature.landing

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.nebulousprime26.mileage_tracker.feature.backup.CsvDestination
import com.nebulousprime26.mileage_tracker.feature.backup.ui.BackupScreen
import com.nebulousprime26.mileage_tracker.feature.backup.ui.ShareSheet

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

    var showBackup by rememberSaveable { mutableStateOf(false) }
    if (showBackup) {
        BackupScreen(backupViewModel, onExit = { showBackup = false })
        return
    }

    var pendingCsv by rememberSaveable { mutableStateOf<Uri?>(null) }
    var showShare by rememberSaveable { mutableStateOf(false) }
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
        busy = backupState is BackupState.Working || backupState is BackupState.CsvReady,
        shareError = (backupState as? BackupState.Failed)?.message,
        onBackup = {
            backupViewModel.dismissBackupState()
            showBackup = true
        },
        onShare = { showShare = true },
    )

    if (showShare) {
        fun select(destination: CsvDestination) {
            showShare = false
            backupViewModel.shareTripsAsCsv(destination)
        }
        ShareSheet(
            onShare = { select(CsvDestination.App) },
            onSave = { select(CsvDestination.Folder) },
            onDismiss = { showShare = false },
        )
    }

    LaunchedEffect(backupState) {
        if (backupState == BackupState.CsvSaved) {
            Toast.makeText(context, R.string.csv_saved, Toast.LENGTH_SHORT).show()
            backupViewModel.dismissBackupState()
        }
        val ready = backupState as? BackupState.CsvReady ?: return@LaunchedEffect
        val uri = ready.uri
        if (ready.destination == CsvDestination.App) {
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
        } else {
            pendingCsv = uri
            try {
                savePicker.launch(uri.lastPathSegment ?: "mileage-trips.csv")
                backupViewModel.dismissBackupState()
            } catch (e: ActivityNotFoundException) {
                pendingCsv = null
                backupViewModel.csvFailed(R.string.csv_error_no_picker)
            }
        }
    }
}