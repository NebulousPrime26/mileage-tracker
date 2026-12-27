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
import com.nebulousprime26.mileage_tracker.feature.backup.ui.BackupSheet
import com.nebulousprime26.mileage_tracker.feature.backup.ui.BackupTask
import com.nebulousprime26.mileage_tracker.feature.backup.ui.ShareSheet

private enum class LandingSheet { Share, Backup }

@Composable
fun LandingRoute(
    versionName: String,
    viewModel: LandingViewModel = viewModel(),
    backupViewModel: BackupViewModel = viewModel(),
    onContinue: () -> Unit,
    onSettings: () -> Unit,
    updateAction: @Composable (enabled: Boolean) -> Unit,
) {
    val backupState by backupViewModel.backupState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var backupTask by rememberSaveable { mutableStateOf<BackupTask?>(null) }
    val task = backupTask
    if (task != null) {
        BackupScreen(task, backupViewModel, onExit = { backupTask = null })
        return
    }

    var pendingCsv by rememberSaveable { mutableStateOf<Uri?>(null) }
    var sheet by rememberSaveable { mutableStateOf<LandingSheet?>(null) }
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
        updateAction = updateAction,
        busy = backupState is BackupState.Working || backupState is BackupState.CsvReady,
        shareError = (backupState as? BackupState.Failed)?.message,
        onBackup = {
            backupViewModel.dismissBackupState()
            sheet = LandingSheet.Backup
        },
        onShare = { sheet = LandingSheet.Share },
    )

    fun select(destination: CsvDestination) {
        sheet = null
        backupViewModel.shareTripsAsCsv(destination)
    }
    when (sheet) {
        LandingSheet.Share -> ShareSheet(
            onShare = { select(CsvDestination.App) },
            onSave = { select(CsvDestination.Folder) },
            onDismiss = { sheet = null },
        )
        LandingSheet.Backup -> BackupSheet(
            onCreate = {
                sheet = null
                backupTask = BackupTask.Create
                backupViewModel.exportTrips()
            },
            onRestore = {
                sheet = null
                backupTask = BackupTask.Restore
            },
            onDismiss = { sheet = null },
        )
        null -> Unit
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