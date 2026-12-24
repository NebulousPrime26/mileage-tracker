package com.nebulousprime26.mileage_tracker.feature.landing

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.nebulousprime26.mileage_tracker.R
import com.nebulousprime26.mileage_tracker.feature.backup.data.EncryptedBackup
import com.nebulousprime26.mileage_tracker.feature.backup.data.Encryption
import com.nebulousprime26.mileage_tracker.feature.backup.data.BackupException
import com.nebulousprime26.mileage_tracker.feature.backup.data.TripBackup
import com.nebulousprime26.mileage_tracker.feature.backup.data.exportDb
import com.nebulousprime26.mileage_tracker.feature.backup.data.shareCsv
import com.nebulousprime26.mileage_tracker.data.database.Trip
import com.nebulousprime26.mileage_tracker.data.database.TripDao
import com.nebulousprime26.mileage_tracker.data.database.DatabaseProvider

import com.nebulousprime26.mileage_tracker.data.preferences.SettingsRepository
import com.nebulousprime26.mileage_tracker.data.preferences.AppLanguage
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogProvider
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogRelease

class LandingViewModel(app: Application) : AndroidViewModel(app) {

    sealed interface BackupState {
        object Idle : BackupState
        object Working : BackupState
        data class ExportPreview(val key: String, val filename: String) : BackupState
        data class Exported(val filename: String) : BackupState
        data class ImportAwaitingKey(val uri: Uri) : BackupState
        data class ImportConfirming(val uri: Uri, val key: String) : BackupState
        data class Imported(val count: Int) : BackupState
        data class Failed(val message: String) : BackupState
    }

    data class ChangelogUiState(
        val allReleases: List<ChangelogRelease> = emptyList(),
        val newReleases: List<ChangelogRelease> = emptyList(),
        val showPopup: Boolean = false,
        val showFullChangelog: Boolean = false,
    )

    private val settingsRepository = SettingsRepository(app)

    private val _changelog = MutableStateFlow(ChangelogUiState())
    val changelog: StateFlow<ChangelogUiState> = _changelog.asStateFlow()

    private var pendingExport: EncryptedBackup? = null
    private val dao: TripDao = DatabaseProvider.getInstance(app).tripDao()

    init {
        // Collect rather than read once: the ViewModel survives the Activity
        // recreation caused by AppCompatDelegate locale changes, so an
        // init-time first() would freeze the changelog in whatever language
        // the app had at first creation.
        viewModelScope.launch {
            settingsRepository.appLanguage.collect { language ->
                reloadChangelog(language)
            }
        }
    }

    private suspend fun reloadChangelog(language: AppLanguage) {
        val provider = ChangelogProvider(
            baseContext = getApplication(),
            languageTag = language.tag,
        )
        val all = provider.loadAll()
        if (all.isEmpty()) return

        val lastSeen = settingsRepository.lastSeenChangelogVersion.first()

        val newReleases: List<ChangelogRelease> = when {
            lastSeen.isBlank() -> all.take(1)
            else -> {
                val idx = all.indexOfFirst { it.version == lastSeen }
                if (idx <= 0) all.take(1) else all.take(idx)
            }
        }

        val latest = all.first().version
        val upToDate = latest == lastSeen

        _changelog.update {
            it.copy(
                allReleases = all,
                newReleases = newReleases,
                showPopup = !upToDate && newReleases.isNotEmpty(),
            )
        }
    }

    private fun resolveMessage(t: Throwable, fallbackRes: Int): String {
        val app = getApplication<Application>()
        return when (t) {
            is BackupException -> app.getString(t.messageRes, *t.args)
            else -> t.message ?: app.getString(fallbackRes)
        }
    }

    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState

    fun dismissChangelog() {
        viewModelScope.launch {
            _changelog.value.allReleases.firstOrNull()?.let {
                settingsRepository.setLastSeenChangelogVersion(it.version)
            }
            _changelog.update { it.copy(showPopup = false) }
        }
    }

    fun openFullChangelog() = _changelog.update { it.copy(showFullChangelog = true) }
    fun closeFullChangelog() = _changelog.update { it.copy(showFullChangelog = false) }

    fun exportTrips() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            _backupState.value = BackupState.Working
            try {
                val backup = exportDb(app)
                pendingExport = backup
                _backupState.value = BackupState.ExportPreview(
                    key = Encryption.formatKey(backup.key),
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
                val key = Encryption.parseKey(pending.key)
                    ?: throw BackupException(R.string.backup_error_invalid_key)
                val bytes = app.contentResolver
                    .openInputStream(pending.uri)?.use { it.readBytes() }
                    ?: throw BackupException(R.string.backup_error_read_file)
                val json = Encryption.decryptBlob(bytes, key)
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

    private val _shareUri = MutableStateFlow<Uri?>(null)
    val shareUri: StateFlow<Uri?> = _shareUri

    fun shareTripsAsCsv() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            try {
                val allTrips = dao.getAll().first()
                if (allTrips.isEmpty()) {
                    _backupState.value = BackupState.Failed(
                        app.getString(R.string.backup_error_no_trips)
                    )
                    return@launch
                }
                _shareUri.value = shareCsv(app, allTrips)
            } catch (t: Throwable) {
                _backupState.value = BackupState.Failed(
                    resolveMessage(t, R.string.backup_error_prepare_csv)
                )
            }
        }
    }

    fun clearShareUri() {
        _shareUri.value = null
    }
}