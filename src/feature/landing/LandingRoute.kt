package com.nebulousprime26.mileage_tracker.feature.landing

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
    val shareUri by backupViewModel.shareUri.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val importPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(backupViewModel::beginImport) }

    LaunchedEffect(shareUri) {
        val uri = shareUri ?: return@LaunchedEffect
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
        backupViewModel.clearShareUri()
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
        onDismiss = backupViewModel::dismissBackupState,
    )
}