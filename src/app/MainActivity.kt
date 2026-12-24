package com.nebulousprime26.mileage_tracker.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.remember

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val versionName = remember { readVersionName() }
            MileageApp(versionName = versionName)
        }
    }

    /**
     * Reads the app's versionName from its own manifest. Returns
     * "unknown" if the manifest doesn't declare one or the lookup fails,
     * so the UI always has something to show.
     */
    private fun readVersionName(): String {
        return try {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0).versionName ?: "unknown"
        } catch (_: Exception) {
            "unknown"
        }
    }
}