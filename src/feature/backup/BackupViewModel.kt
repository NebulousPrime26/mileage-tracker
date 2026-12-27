package com.nebulousprime26.mileage_tracker.feature.backup

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.data.database.DatabaseProvider
import com.nebulousprime26.mileage_tracker.data.database.TripDao
import com.nebulousprime26.mileage_tracker.feature.backup.data.BackupEncryption
import com.nebulousprime26.mileage_tracker.feature.backup.data.BackupException
import com.nebulousprime26.mileage_tracker.feature.backup.data.EncryptedBackup
import com.nebulousprime26.mileage_tracker.feature.backup.data.TripBackup
import com.nebulousprime26.mileage_tracker.feature.backup.data.exportDb
import com.nebulousprime26.mileage_tracker.feature.backup.data.saveSharedCsv
import com.nebulousprime26.mileage_tracker.feature.backup.data.shareCsv
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface BackupState {
    object Idle : BackupState
    object Working : BackupState
    data class ExportPreview(val key: String, val filename: String) : BackupState
    data class Exported(val filename: String) : BackupState
    data class ImportAwaitingKey(val uri: Uri) : BackupState
    data class ImportConfirming(val uri: Uri, val key: String) : BackupState
    data class Imported(val count: Int) : BackupState
    data class CsvReady(val uri: Uri) : BackupState
    object CsvSaved : BackupState
    data class Failed(val message: String, @StringRes val title: Int = R.string.backup_error_title) : BackupState
}

class BackupViewModel internal constructor(
    app: Application,
    private val dao: TripDao,
) : AndroidViewModel(app) {
    constructor(app: Application) : this(app, DatabaseProvider.getInstance(app).tripDao())

    private var pendingExport: EncryptedBackup? = null

    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState

    private fun resolveMessage(t: Throwable, fallbackRes: Int): String {
        val app = getApplication<Application>()
        return when (t) {
            is BackupException -> app.getString(t.messageRes, *t.args)
            else -> t.message ?: app.getString(fallbackRes)
        }
    }

    fun exportTrips() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _backupState.value = BackupState.Working
            try {
                val backup = exportDb(app)
                pendingExport = backup
                _backupState.value = BackupState.ExportPreview(
                    key = BackupEncryption.formatKey(backup.key),
                    filename = backup.filename,
                )
            } catch (t: Throwable) {
                pendingExport = null
                _backupState.value = BackupState.Failed(
                    resolveMessage(t, R.string.backup_error_export_failed)
                )
            }
        }
    }

    fun confirmExport() {
        val pending = pendingExport ?: run {
            _backupState.value = BackupState.Failed(
                getApplication<Application>()
                    .getString(R.string.backup_error_nothing_to_export)
            )
            return
        }
        viewModelScope.launch {
            _backupState.value = BackupState.Working
            try {
                TripBackup.writeToDownloads(
                    context = getApplication(),
                    filename = pending.filename,
                    bytes = pending.blob,
                )
                pendingExport = null
                _backupState.value = BackupState.Exported(pending.filename)
            } catch (t: Throwable) {
                pendingExport = null
                _backupState.value = BackupState.Failed(
                    resolveMessage(t, R.string.backup_error_export_failed)
                )
            }
        }
    }

    fun cancelExport() {
        pendingExport = null
        _backupState.value = BackupState.Idle
    }

    fun beginImport(uri: Uri) {
        _backupState.value = BackupState.ImportAwaitingKey(uri)
    }

    fun submitImportKey(uri: Uri, keyInput: String) {
        _backupState.value = BackupState.ImportConfirming(uri, keyInput)
    }

    fun confirmImport() {
        val pending = _backupState.value as? BackupState.ImportConfirming ?: return
        viewModelScope.launch {
            _backupState.value = BackupState.Working
            val app = getApplication<Application>()
            try {
                val key = BackupEncryption.parseKey(pending.key)
                    ?: throw BackupException(R.string.backup_error_invalid_key)
                val bytes = app.contentResolver
                    .openInputStream(pending.uri)?.use { it.readBytes() }
                    ?: throw BackupException(R.string.backup_error_read_file)
                val json = BackupEncryption.decryptBlob(bytes, key)
                    ?: throw BackupException(R.string.backup_error_decrypt)
                val importedTrips = TripBackup.deserializeTrips(json)
                dao.replaceAll(importedTrips)
                _backupState.value = BackupState.Imported(importedTrips.size)
            } catch (t: Throwable) {
                _backupState.value = BackupState.Failed(
                    resolveMessage(t, R.string.backup_error_import_failed)
                )
            }
        }
    }

    fun dismissBackupState() {
        _backupState.value = BackupState.Idle
    }

    fun shareTripsAsCsv() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _backupState.value = BackupState.Working
            try {
                val allTrips = dao.getAll().first()
                if (allTrips.isEmpty()) {
                    csvFailed(R.string.backup_error_no_trips)
                    return@launch
                }
                _backupState.value = BackupState.CsvReady(shareCsv(app, allTrips))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                _backupState.value = BackupState.Failed(
                    resolveMessage(t, R.string.backup_error_prepare_csv), R.string.csv_error_title,
                )
            }
        }
    }

    fun saveCsvToDocument(source: Uri?, destination: Uri) {
        if (source == null) {
            csvFailed(R.string.csv_error_source)
            return
        }
        viewModelScope.launch {
            _backupState.value = BackupState.Working
            try {
                saveSharedCsv(getApplication(), source, destination)
                _backupState.value = BackupState.CsvSaved
            } catch (e: BackupException) {
                csvFailed(e.messageRes)
            } catch (e: IOException) {
                csvFailed(R.string.csv_error_save)
            } catch (e: SecurityException) {
                csvFailed(R.string.csv_error_save)
            }
        }
    }

    internal fun csvFailed(@StringRes message: Int) {
        _backupState.value = BackupState.Failed(getApplication<Application>().getString(message), R.string.csv_error_title)
    }
}
