package com.nebulousprime26.mileage_tracker.feature.backup.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.core.ui.ActionListRow
import com.nebulousprime26.mileage_tracker.core.ui.AdaptiveRow
import com.nebulousprime26.mileage_tracker.feature.backup.BackupState
import com.nebulousprime26.mileage_tracker.feature.backup.BackupViewModel

private enum class BackupTask { Create, Restore }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackupScreen(viewModel: BackupViewModel, onExit: () -> Unit) {
    val state by viewModel.backupState.collectAsStateWithLifecycle()
    var task by rememberSaveable { mutableStateOf<BackupTask?>(null) }
    val context = LocalContext.current
    val file = when (val current = state) {
        is BackupState.ImportAwaitingKey -> current
        is BackupState.ImportConfirming -> current.file
        else -> null
    }
    val busy = state == BackupState.Working || file?.checking == true
    var actionError by remember(task) { mutableStateOf<Int?>(null) }

    fun back() {
        if (busy) return
        viewModel.dismissBackupState()
        if (task == null) onExit() else task = null
    }
    BackHandler { back() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.beginImport(uri)
    }
    fun chooseFile() {
        actionError = null
        try {
            picker.launch(arrayOf("*/*"))
        } catch (e: ActivityNotFoundException) {
            actionError = R.string.backup_no_picker
        }
    }
    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) viewModel.confirmExport() else actionError = R.string.backup_downloads_permission
    }

    LaunchedEffect(state) {
        val message = when (val result = state) {
            is BackupState.Exported -> context.getString(R.string.export_done_message, result.filename)
            is BackupState.Imported -> context.resources.getQuantityString(R.plurals.trips_restored, result.count, result.count)
            else -> return@LaunchedEffect
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        viewModel.dismissBackupState()
        task = null
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(when (task) {
                BackupTask.Create -> R.string.create_backup
                BackupTask.Restore -> R.string.restore_backup
                null -> R.string.landing_backup
            })) },
            navigationIcon = {
                IconButton(onClick = ::back, enabled = !busy) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                }
            },
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (task) {
                null -> Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column {
                        ActionListRow(stringResource(R.string.create_backup), stringResource(R.string.create_backup_description),
                            Icons.Filled.Add, onClick = {
                                task = BackupTask.Create
                                viewModel.exportTrips()
                            })
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        ActionListRow(stringResource(R.string.restore_backup), stringResource(R.string.restore_backup_description),
                            Icons.Filled.Refresh, onClick = {
                                task = BackupTask.Restore
                                chooseFile()
                            })
                    }
                }
                BackupTask.Create -> {
                    val preview = state as? BackupState.ExportPreview
                    if (preview != null) {
                        RecoveryKeyPanel(preview)
                        Button(onClick = {
                            actionError = null
                            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                                context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                            ) {
                                storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            } else viewModel.confirmExport()
                        }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save_to_downloads)) }
                    } else if (!busy && state !is BackupState.Exported) {
                        Button(onClick = viewModel::exportTrips) { Text(stringResource(R.string.create_backup)) }
                    }
                }
                BackupTask.Restore -> {
                    if (file != null) {
                        RestoreForm(file, onChoose = ::chooseFile, onReview = { viewModel.submitImportKey(file.uri, it) })
                    } else if (!busy && state !is BackupState.Imported) {
                        Text(stringResource(R.string.restore_backup_description))
                        Button(onClick = ::chooseFile) { Text(stringResource(R.string.choose_backup_file)) }
                    }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            val error = actionError?.let { stringResource(it) } ?: (state as? BackupState.Failed)?.message
            if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
        }
    }

    (state as? BackupState.ImportConfirming)?.let { preview ->
        ImportConfirmDialog(
            existingCount = preview.existingCount,
            backupCount = preview.trips.size,
            onConfirm = viewModel::confirmImport,
            onDismiss = viewModel::cancelImportConfirmation,
        )
    }
}

@Composable
private fun RecoveryKeyPanel(preview: BackupState.ExportPreview) {
    val context = LocalContext.current
    Text(stringResource(R.string.export_key_warning), style = MaterialTheme.typography.bodyMedium)
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AdaptiveRow(equalWidth = false, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.recovery_key), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(context.getString(R.string.recovery_key), preview.key)
                    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
                    clipboard.setPrimaryClip(clip)
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        Toast.makeText(context, R.string.export_key_copied, Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.copy_key)) }
            }
            Text(preview.key, fontFamily = FontFamily.Monospace)
        }
    }
    Text(stringResource(R.string.export_key_backup_will_be, preview.filename), style = MaterialTheme.typography.bodySmall)
    preview.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun RestoreForm(file: BackupState.ImportAwaitingKey, onChoose: () -> Unit, onReview: (String) -> Unit) {
    val context = LocalContext.current
    var key by remember(file.uri) { mutableStateOf("") }
    var edited by remember(file) { mutableStateOf(false) }
    var emptyClipboard by remember(file.uri) { mutableStateOf(false) }
    val error = if (emptyClipboard) stringResource(R.string.no_key_to_paste) else file.error?.takeUnless { edited }
    Text(stringResource(R.string.selected_backup), style = MaterialTheme.typography.labelLarge)
    Text(file.filename, style = MaterialTheme.typography.titleMedium)
    OutlinedButton(onClick = onChoose, enabled = !file.checking) { Text(stringResource(R.string.change_file)) }
    OutlinedTextField(
        value = key,
        onValueChange = { key = it; edited = true; emptyClipboard = false },
        label = { Text(stringResource(R.string.recovery_key)) },
        supportingText = { Text(error ?: stringResource(R.string.import_key_message)) },
        isError = error != null,
        singleLine = true,
        enabled = !file.checking,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(onClick = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
        emptyClipboard = text.isNullOrBlank()
        if (!text.isNullOrBlank()) { key = text; edited = true }
    }, enabled = !file.checking) { Text(stringResource(R.string.paste_key)) }
    Button(
        onClick = { edited = false; emptyClipboard = false; onReview(key) },
        enabled = key.isNotBlank() && !file.checking,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.review_restore)) }
}
