package com.nebulousprime26.mileage_tracker.feature.update

import android.app.Application
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nebulousprime26.mileage_tracker.data.preferences.SettingsRepository
import com.nebulousprime26.mileage_tracker.feature.changelog.ChangelogRelease
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

sealed interface UpdateState {
    object Idle : UpdateState
    object Checking : UpdateState
    object NoInternet : UpdateState
    object CheckFailed : UpdateState
    object UpToDate : UpdateState
    
    data class Available(val release: UpdateRelease) : UpdateState
    
    data class Downloading(
        val release: UpdateRelease,
        val downloadedBytes: Long,
    ) : UpdateState
    
    data class Ready(val update: DownloadedUpdate) : UpdateState
    
    data class InstallPermissionRequired(
        val update: DownloadedUpdate,
    ) : UpdateState

    data class Discarding(val update: DownloadedUpdate) : UpdateState
    data class DiscardFailed(val update: DownloadedUpdate) : UpdateState
    
    object Installing : UpdateState
    
    object Installed : UpdateState
    
    data class Failed(
        val diagnostic: String,
    ) : UpdateState
}

internal val UpdateState.downloadToDiscard: DownloadedUpdate?
    get() = when (this) {
        is UpdateState.Ready -> update
        is UpdateState.InstallPermissionRequired -> update
        is UpdateState.DiscardFailed -> update
        else -> null
    }

class UpdateViewModel(app: Application, savedStateHandle: SavedStateHandle) : AndroidViewModel(app) {
    private val repository = UpdateRepository(app)
    private val installer = UpdateInstaller(app)
    private val settings = SettingsRepository(app)
    
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state = _state.asStateFlow()

    private val _dialogVisible = savedStateHandle.getMutableStateFlow("updateDialogVisible", false)
    val dialogVisible = _dialogVisible.asStateFlow()

    private val _startupUpdate = MutableStateFlow<UpdateRelease?>(null)
    val startupUpdate = _startupUpdate.asStateFlow()
    
    private var operation: Job? = null
    private var startupCheck: Job? = null
    private var startupCheckAttempted = false

    init {
        viewModelScope.launch {
            try {
                settings.automaticUpdateChecks.collect { enabled ->
                    if (!enabled) {
                        startupCheck?.cancel()
                        dismissStartupUpdate()
                    }
                }
            } catch (e: IOException) {
                Log.w(TAG, "Could not observe automatic update preference", e)
            }
        }
        viewModelScope.launch {
            UpdateInstaller.status.collect { status ->
                if (status != null) onInstallationStatus(status)
            }
        }
    }

    fun checkForUpdateOnStartup() {
        if (startupCheckAttempted) return
        startupCheckAttempted = true
        if (_state.value != UpdateState.Idle || operation?.isActive == true) return

        startupCheck = viewModelScope.launch {
            try {
                if (!settings.automaticUpdateChecks.first()) return@launch

                if (!activeNetworkCapabilities().hasWifiInternet()) return@launch

                val release = repository.checkForUpdate()
                ensureActive()
                if (release != null) {
                    _state.value = UpdateState.Available(release)
                    _startupUpdate.value = release
                }
            } catch (e: IOException) {
                Log.w(TAG, "Automatic update check failed", e)
            } catch (e: SecurityException) {
                Log.w(TAG, "Automatic update check was not permitted", e)
            }
        }
    }

    fun dismissStartupUpdate() {
        _startupUpdate.value = null
    }

    fun openUpdateDialog() {
        dismissStartupUpdate()
        when (_state.value) {
            UpdateState.Idle, UpdateState.UpToDate, UpdateState.NoInternet, UpdateState.CheckFailed -> checkForUpdate()
            else -> Unit
        }
        _dialogVisible.value = true
    }

    fun dismissUpdateDialog() {
        discardPendingDownload()
        acknowledgeInstallerFailure()
        _dialogVisible.value = false
    }

    private fun acknowledgeInstallerFailure() {
        if (_state.value is UpdateState.Failed && UpdateInstaller.status.value is InstallationStatus.Failed) {
            UpdateInstaller.publishStatus(null)
            _state.value = UpdateState.Idle
        }
    }

    internal suspend fun loadReleaseNotes(release: UpdateRelease, language: String): Result<ChangelogRelease> =
        try {
            Result.success(repository.loadReleaseNotes(release, language))
        } catch (e: IOException) {
            Log.w(TAG, "Unable to load release notes for ${release.tagName} ($language)", e)
            Result.failure(e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Release notes request was not permitted", e)
            Result.failure(e)
        }
    
    fun checkForUpdate() {
        acknowledgeInstallerFailure()
        startupCheck?.cancel()
        dismissStartupUpdate()
        runOperation(
            initial = UpdateState.Checking,
            onCancelled = UpdateState.Idle,
        ) {
            _state.value = try {
                manualCheckResult()
            } catch (e: SecurityException) {
                Log.w(TAG, "Manual update check was not permitted", e)
                UpdateState.CheckFailed
            }
        }
    }

    private fun activeNetworkCapabilities(): NetworkCapabilities? {
        val connectivity = getApplication<Application>().getSystemService(ConnectivityManager::class.java) ?: return null
        return connectivity.getNetworkCapabilities(connectivity.activeNetwork)
    }

    private suspend fun manualCheckResult(): UpdateState {
        if (!activeNetworkCapabilities().hasValidatedInternet()) return UpdateState.NoInternet

        return try {
            val release = repository.checkForUpdate()
            if (release == null) UpdateState.UpToDate else UpdateState.Available(release)
        } catch (e: IOException) {
            Log.w(TAG, "Manual update check failed", e)
            if (activeNetworkCapabilities().hasValidatedInternet()) UpdateState.CheckFailed else UpdateState.NoInternet
        }
    }
    
    fun download() {
        val available = _state.value as? UpdateState.Available
            ?: error("An available update is required before downloading")
        
        runOperation(
            initial = UpdateState.Downloading(available.release, 0),
            onCancelled = available,
        ) {
            val downloaded = repository.download(available.release) { bytes ->
                _state.value = UpdateState.Downloading(
                    available.release,
                    bytes,
                )
            }
            
            _state.value = UpdateState.Ready(downloaded)
        }
    }
    
    fun cancelDownload() {
        check(_state.value is UpdateState.Downloading) {
            "No update download is running"
        }
        operation?.cancel()
    }

    fun discardPendingDownload() {
        val current = _state.value
        val update = current.downloadToDiscard ?: return
        runOperation(initial = UpdateState.Discarding(update), onCancelled = current) {
            update.discard()
            _state.value = UpdateState.Available(update.release)
        }
    }
    
    fun installPermissionIntent(): Intent = installer.permissionIntent()
    
    fun install() {
        val update = when (val current = _state.value) {
            is UpdateState.Ready -> current.update
            is UpdateState.InstallPermissionRequired -> current.update
            else -> error("A downloaded update is required before installation")
        }
        
        UpdateInstaller.publishStatus(null)
        runOperation(
            initial = UpdateState.Installing,
            onCancelled = UpdateState.Ready(update),
        ) {
            if (!installer.canInstallPackages()) {
                _state.value = UpdateState.InstallPermissionRequired(update)
            } else {
                installer.install(update.apk, installer.statusReceiver())
            }
        }
    }

    fun onInstallPermissionResult() {
        if (_state.value is UpdateState.InstallPermissionRequired &&
            installer.canInstallPackages()
        ) {
            install()
        }
    }

    fun onExternalActionFailed(error: RuntimeException) {
        reportFailure(error)
    }

    private fun onInstallationStatus(status: InstallationStatus) {
        _state.value = when (status) {
            is InstallationStatus.ConfirmationRequired -> {
                _dialogVisible.value = false
                UpdateState.Idle
            }
            InstallationStatus.Installed -> {
                _dialogVisible.value = false
                UpdateState.Installed
            }
            
            is InstallationStatus.Failed -> {
                Log.e(TAG, "Installation failed: ${status.diagnostic}")
                _dialogVisible.value = true
                UpdateState.Failed(status.diagnostic)
            }
        }
    }
    
    private fun runOperation(
        initial: UpdateState,
        onCancelled: UpdateState,
        block: suspend () -> Unit,
    ) {
        check(operation?.isActive != true) {
            "Another update operation is already running"
        }
        
        _state.value = initial
        
        operation = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                _state.value = onCancelled
                throw e
            } catch (e: IOException) {
                reportFailure(e)
            } catch (e: SecurityException) {
                reportFailure(e)
            }
        }
    }
    
    private fun reportFailure(error: Exception) {
        Log.e(TAG, "Update operation failed", error)
        val current = _state.value
        if (current == UpdateState.Installing || current is UpdateState.InstallPermissionRequired) {
            _dialogVisible.value = true
        }
        _state.value = if (current is UpdateState.Discarding) {
            UpdateState.DiscardFailed(current.update)
        } else {
            UpdateState.Failed(error.message ?: "Update operation failed")
        }
    }
    
    private companion object {
        const val TAG = "UpdateViewModel"
    }
}

internal fun NetworkCapabilities?.hasValidatedInternet(): Boolean =
    this != null &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

internal fun NetworkCapabilities?.hasWifiInternet(): Boolean =
    this != null &&
        hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
        !hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) &&
        hasValidatedInternet()