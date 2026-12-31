package com.nebulousprime26.mileage_tracker.feature.update

import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log

class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = UpdateInstaller.readStatus(intent)
        if (status is InstallationStatus.ConfirmationRequired) {
            try {
                context.startActivity(
                    Intent(status.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: ActivityNotFoundException) {
                reportLaunchFailure(e)
                return
            } catch (e: SecurityException) {
                reportLaunchFailure(e)
                return
            }
        } else if (status is InstallationStatus.Failed) {
            Log.e(TAG, "Installation failed: ${status.diagnostic}")
        }
        UpdateInstaller.publishStatus(status)
    }

    private fun reportLaunchFailure(error: RuntimeException) {
        Log.e(TAG, "Could not open installer confirmation", error)
        UpdateInstaller.publishStatus(
            InstallationStatus.Failed(
                PackageInstaller.STATUS_FAILURE,
                error.message ?: "Could not open installer confirmation",
            )
        )
    }

    private companion object {
        const val TAG = "UpdateInstallReceiver"
    }
}
