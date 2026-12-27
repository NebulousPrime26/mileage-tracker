package com.nebulousprime26.mileage_tracker.feature.backup

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.data.database.DatabaseProvider
import com.nebulousprime26.mileage_tracker.data.database.Trip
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException

enum class CsvDestination { Folder, App }

sealed interface BackupState {
    object Idle : BackupState
    object Working : BackupState
    data class ExportPreview(val key: String, val filename: String, val error: String? = null) : BackupState
    data class Exported(val filename: String) : BackupState
    data class ImportAwaitingKey(
        val uri: Uri,
        val filename: String,
        val error: String? = null,
        val checking: Boolean = false,
    ) : BackupState
    data class ImportConfirming(
        val file: ImportAwaitingKey,
        val existingCount: Int,
        val trips: List<Trip>,
    ) : BackupState
    data class Imported(val count: Int) : BackupState
    data class CsvReady(val uri: Uri, val destination: CsvDestination) : BackupState
    object CsvSaved : BackupState
    data class Failed(val message: String) : BackupState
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
                val backup = withContext(Dispatchers.IO) { exportDb(app) }
                pendingExport = backup
                _backupState.value = BackupState.ExportPreview(
                    key = BackupEncryption.formatKey(backup.key),
                    filename = backup.filename,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: android.database.SQLException) {
                pendingExport = null
                _backupState.value = BackupState.Failed(resolveMessage(e, R.string.backup_error_export_failed))
            } catch (e: java.security.GeneralSecurityException) {
                pendingExport = null
                _backupState.value = BackupState.Failed(resolveMessage(e, R.string.backup_error_export_failed))
            } catch (e: JSONException) {
                pendingExport = null
                _backupState.value = BackupState.Failed(resolveMessage(e, R.string.backup_error_export_failed))
            }
        }
    }

    fun confirmExport() {
        val preview = _backupState.value as? BackupState.ExportPreview ?: return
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
                withContext(Dispatchers.IO) {
                    TripBackup.writeToDownloads(
                        context = getApplication(),
                        filename = pending.filename,
                        bytes = pending.blob,
                    )
                }
                pendingExport = null
                _backupState.value = BackupState.Exported(pending.filename)
            } catch (e: IOException) {
                _backupState.value = preview.copy(error = resolveMessage(e, R.string.backup_error_export_failed))
            } catch (e: BackupException) {
                _backupState.value = preview.copy(error = resolveMessage(e, R.string.backup_error_export_failed))
            } catch (e: SecurityException) {
                _backupState.value = preview.copy(error = resolveMessage(e, R.string.backup_error_export_failed))
            }
        }
    }

    fun beginImport(uri: Uri) {
        viewModelScope.launch {
            _backupState.value = BackupState.Working
            val resolver = getApplication<Application>().contentResolver
            try {
                val filename = withContext(Dispatchers.IO) {
                    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0 && it.moveToFirst()) it.getString(index) else null
                    } ?: uri.lastPathSegment?.substringAfterLast('/') ?: uri.toString()
                }
                _backupState.value = BackupState.ImportAwaitingKey(uri, filename)
            } catch (e: SecurityException) {
                _backupState.value = BackupState.Failed(resolveMessage(e, R.string.backup_error_read_file))
            }
        }
    }

    fun submitImportKey(uri: Uri, keyInput: String) {
        val file = _backupState.value as? BackupState.ImportAwaitingKey ?: return
        if (file.uri != uri || file.checking) return
        viewModelScope.launch {
            _backupState.value = file.copy(error = null, checking = true)
            val app = getApplication<Application>()
            try {
                val trips = withContext(Dispatchers.IO) {
                    val key = BackupEncryption.parseKey(keyInput)
                        ?: throw BackupException(R.string.backup_error_invalid_key)
                    val bytes = app.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw BackupException(R.string.backup_error_read_file)
                    val json = BackupEncryption.decryptBlob(bytes, key)
                        ?: throw BackupException(R.string.backup_error_decrypt)
                    TripBackup.deserializeTrips(json)
                }
                _backupState.value = BackupState.ImportConfirming(file.copy(error = null), dao.countTrips(), trips)
            } catch (e: BackupException) {
                _backupState.value = file.copy(error = resolveMessage(e, R.string.backup_error_import_failed))
            } catch (e: IOException) {
                _backupState.value = file.copy(error = app.getString(R.string.backup_error_read_file))
            } catch (e: SecurityException) {
                _backupState.value = file.copy(error = app.getString(R.string.backup_error_read_file))
            } catch (e: JSONException) {
                _backupState.value = file.copy(error = app.getString(R.string.backup_error_import_failed))
            } catch (e: android.database.SQLException) {
                _backupState.value = file.copy(error = resolveMessage(e, R.string.backup_error_import_failed))
            }
        }
    }

    fun cancelImportConfirmation() {
        val preview = _backupState.value as? BackupState.ImportConfirming ?: return
        _backupState.value = preview.file
    }

    fun confirmImport() {
        val preview = _backupState.value as? BackupState.ImportConfirming ?: return
        viewModelScope.launch {
            _backupState.value = BackupState.Working
            try {
                dao.replaceAll(preview.trips)
                _backupState.value = BackupState.Imported(preview.trips.size)
            } catch (e: android.database.SQLException) {
                _backupState.value = preview.file.copy(error = resolveMessage(e, R.string.backup_error_import_failed))
            }
        }
    }

    fun dismissBackupState() {
        pendingExport = null
        _backupState.value = BackupState.Idle
    }

    fun shareTripsAsCsv(destination: CsvDestination) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _backupState.value = BackupState.Working
            try {
                val allTrips = dao.getAll().first()
                if (allTrips.isEmpty()) {
                    csvFailed(R.string.backup_error_no_trips)
                    return@launch
                }
                _backupState.value = BackupState.CsvReady(shareCsv(app, allTrips), destination)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                _backupState.value = BackupState.Failed(
                    resolveMessage(t, R.string.backup_error_prepare_csv),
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
        _backupState.value = BackupState.Failed(getApplication<Application>().getString(message))
    }
}
