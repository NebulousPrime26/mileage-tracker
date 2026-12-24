package com.nebulousprime26.mileage_tracker.feature.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.Dispatchers 
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

sealed interface InstallationStatus {
    data class ConfirmationRequired(val intent: Intent) : InstallationStatus
    object Installed : InstallationStatus
    data class Failed(val code: Int, val diagnostic: String) : InstallationStatus
}

class UpdateInstaller(context: Context) {
    private val app = context.applicationContext
    private val installer = app.packageManager.packageInstaller
    
    fun canInstallPackages(): Boolean =
        app.packageManager.canRequestPackageInstalls()
    
    fun permissionIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${app.packageName}"),
        )

    fun statusReceiver(): IntentSender =
        PendingIntent.getBroadcast(
            app,
            0,
            Intent(app, UpdateInstallReceiver::class.java).apply {
                action = "${app.packageName}.UPDATE_INSTALL_STATUS"
            },
            PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                },
        ).intentSender
    
    suspend fun install(
        apk: File,
        statusReceiver: IntentSender,
    ) = withContext(Dispatchers.IO) {
        if (!canInstallPackages()) {
            throw SecurityException("Permission to install app updates is required")
        }
        if (!apk.isFile || apk.length() == 0L) {
            throw IOException("Downloaded APK is missing or empty")
        }
        
        val parameters = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        ).apply {
            setAppPackageName(app.packageName)
            setSize(apk.length())
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(
                    PackageInstaller.SessionParams.USER_ACTION_REQUIRED
                )
            }
        }
        
        val sessionId = installer.createSession(parameters)
        var committed = false
        
        try {
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, apk.length()).use { output ->
                    apk.inputStream().use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                    }
                    
                    session.fsync(output)
                }
                
                currentCoroutineContext().ensureActive()
                session.commit(statusReceiver)
                committed = true
            }
        } finally {
            if (committed) {
                if (!apk.delete()) {
                    Log.w(TAG, "Could not remove APK copied to installation session")
                }
            } else {
                try {
                    installer.abandonSession(sessionId)
                } catch (e: IllegalStateException) {
                    Log.w(TAG, "Uncommitted installation session already closed", e)
                } catch (e: SecurityException) {
                    Log.w(TAG, "Could not abandon installation session", e)
                }
            }
        }
    }
    
    companion object {
        private const val TAG = "UpdateInstaller"

        private val _status = MutableStateFlow<InstallationStatus?>(null)
        internal val status = _status.asStateFlow()

        internal fun publishStatus(status: InstallationStatus?) {
            _status.value = status
        }
        
        fun readStatus(result: Intent): InstallationStatus {
            val status = result.getIntExtra(
                PackageInstaller.EXTRA_STATUS,
                PackageInstaller.STATUS_FAILURE,
            )
            
            return when (status) {
                PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                    val confirmation = confirmationIntent(result)
                    
                    if (confirmation != null) {
                        InstallationStatus.ConfirmationRequired(confirmation)
                    } else {
                        InstallationStatus.Failed(
                            PackageInstaller.STATUS_FAILURE_INVALID,
                            "Installer confirmation intent is missing",
                        )
                    }
                }
                
                PackageInstaller.STATUS_SUCCESS ->
                    InstallationStatus.Installed
                    
                else -> InstallationStatus.Failed(
                    status,
                    result.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
                        ?: "Installation failed with status $status"
                )
            }
        }
        
        @Suppress("DEPRECATION")
        private fun confirmationIntent(result: Intent): Intent? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                result.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            }
    }
}