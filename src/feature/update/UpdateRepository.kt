package com.nebulousprime26.mileage_tracker.feature.update

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class UpdateRelease(
    val versionCode: Long,
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String,
)

data class DownloadedUpdate(
    val release: UpdateRelease,
    val apk: File,
) {
    internal suspend fun discard(): Unit = withContext(Dispatchers.IO) {
        if (!apk.delete() && apk.exists()) {
            throw IOException("Could not remove the downloaded update")
        }
    }
}

class UpdateRepository(context: Context) {
    private val app = context.applicationContext
    
    suspend fun checkForUpdate(): UpdateRelease? =
        withContext(Dispatchers.IO) {
            try {
                readLatestRelease()
            } catch (e: JSONException) {
                throw IOException("Invalid release or update metadata", e)
            }
        }
    
    suspend fun download(
        release: UpdateRelease,
        onProgress: (downloadedBytes: Long) -> Unit,
    ): DownloadedUpdate = withContext(Dispatchers.IO) {
        val directory = File(app.cacheDir, "updates")
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("could not create update directory")
        }
        
        val apk = File.createTempFile("mileage-update-", ".apk", directory)
        var verified = false
        
        try {
            apk.outputStream().use { output ->
                val downloaded = transfer(
                    url = release.downloadUrl,
                    output = output,
                    limit = release.sizeBytes,
                    onProgress = onProgress,        
                )
                
                if (downloaded != release.sizeBytes) {
                    throw IOException("Downloaded APK size does not match metadata")
                }
            }
            
            val digest = MessageDigest.getInstance("SHA-256")
            apk.inputStream().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            
            val actualHash = digest.digest().joinToString("") {
                "%02x".format(Locale.ROOT, it.toInt() and 0xff)
            }
            
            if (!actualHash.equals(release.sha256, ignoreCase = true)) {
                throw IOException("Downloaded APK checksum does not match metadata")
            }
            
            @Suppress("DEPRECATION")
            val archive = app.packageManager.getPackageArchiveInfo(
                apk.absolutePath,
                0,
            ) ?: throw IOException("Downloaded file is not a readable APK")
            
            if (
                archive.packageName != app.packageName ||
                PackageInfoCompat.getLongVersionCode(archive) != release.versionCode ||
                archive.versionName != release.versionName
            ) {
                throw IOException("Downloaded APK package or version does not match metadata")
            }
            
            if (release.versionCode <= installedVersionCode()) {
                throw IOException("Downloaded APK is not newer than the installed app")
            }
            
            verified = true
            DownloadedUpdate(release, apk)
        } finally {
            if (!verified && apk.exists() && !apk.delete()) {
                android.util.Log.w(TAG, "Could not remove incomplete update")
            }
        }
    }
    
    private suspend fun readLatestRelease(): UpdateRelease? {
        val release = JSONObject(readText(LATEST_RELEASE_URL, MAX_RELEASE_BYTES))
        
        if (release.getBoolean("draft") || release.getBoolean("prerelease")) {
            throw IOException("Expected a published stable version")
        }
        
        val assets = release.getJSONArray("assets")
        
        fun asset(name: String): JSONObject {
            for (index in 0 until assets.length()) {
                val candidate = assets.getJSONObject(index)
                if (candidate.getString("name") == name) return candidate
            }
            
            throw IOException("Release asset is missing: $name")
        }
        
        val metadataAsset = asset("update.json")
        val metadataUrl = metadataAsset.getString("browser_download_url")
        validateAssetUrl(metadataUrl)
        
        val metadata = JSONObject(readText(metadataUrl, MAX_METADATA_BYTES))
        
        if (metadata.getInt("schemaVersion") != 1) {
            throw IOException("Unsupported update metadata version")
        }
        if (metadata.getString("applicationId") != app.packageName) {
            throw IOException("Update metadata targets a different application")
        }
        
        val versionCode = metadata.getLong("versionCode")
        val versionName = metadata.getString("versionName")
        val size = metadata.getLong("sizeBytes")
        val hash = metadata.getString("sha256")
        
        if (
            versionCode !in 1..Int.MAX_VALUE.toLong() ||
            versionName.isBlank() ||
            size !in 1..MAX_APK_BYTES ||
            !hash.matches(Regex("[0-9a-fA-F]{64}"))
        ) {
            throw IOException("Update metadata contains invalid values")
        }
        
        val apkAsset = asset(metadata.getString("apkAsset"))
        val downloadUrl = apkAsset.getString("browser_download_url")
        validateAssetUrl(downloadUrl)
        
        if (apkAsset.getLong("size") != size) {
            throw IOException("Release asset size does not match update metadata")
        }
        
        if (versionCode <= installedVersionCode()) return null
        
        return UpdateRelease(
            versionCode = versionCode,
            versionName = versionName,
            releaseNotes = release.optString("body", ""),
            downloadUrl = downloadUrl,
            sizeBytes = size,
            sha256 = hash,
        )
    }
    
    @Suppress("DEPRECATION")
    private fun installedVersionCode(): Long =
        PackageInfoCompat.getLongVersionCode(
            app.packageManager.getPackageInfo(app.packageName, 0)
        )
        
    private fun validateAssetUrl(value: String) {
        val url = URL(value)
        
        if (
            url.protocol != "https" ||
            url.host != "github.com" ||
            url.port !in listOf(-1, 443) ||
            url.userInfo != null ||
            !url.path.startsWith(ASSET_PATH_PREFIX)
        ) {
            throw IOException("Unexpected GitHub release asset URL")
        }
    }
    
    private suspend fun readText(url: String, limit: Long): String {
        val output = ByteArrayOutputStream()
        transfer(url, output, limit) {}
        return output.toString(Charsets.UTF_8.name())
    }
    
    private suspend fun transfer(
        url: String,
        output: OutputStream,
        limit: Long,
        onProgress: (Long) -> Unit,
    ): Long {
        var current = URL(url)
        
        repeat(6) {
            currentCoroutineContext().ensureActive()
            
            if (
                current.protocol != "https" ||
                current.host !in ALLOWED_HOSTS ||
                current.port !in listOf(-1, 443) ||
                current.userInfo != null
            ) {
                throw IOException("Unexpected update download host")
            }
            
            val connection = current.openConnection() as HttpURLConnection
            
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 15_000
                connection.readTimeout = 30_000
                connection.setRequestProperty("User-Agent", "MileageTracker-Updater")
                connection.setRequestProperty("Accept-Encoding", "identity")
                connection.setRequestProperty(
                    "Accept",
                    if (current.host == "api.github.com") {
                        "application/vnd.github+json"
                    } else {
                        "application/octet-stream"
                    },
                )
                
                val status = connection.responseCode
                
                if (status in REDIRECT_CODES) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IOException("Download redirect has no destination")
                    current = URL(current, location)
                } else {
                    if (status != HttpURLConnection.HTTP_OK) {
                        throw IOException("Update request failed with HTTP $status")
                    }
                    if (connection.contentLengthLong > limit) {
                        throw IOException("Update response exceeds the permitted size")
                    }
                    
                    var total = 0L
                    
                    connection.inputStream.use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            
                            total += count
                            if (total > limit) {
                                throw IOException("Update response exceeds the permitted size")
                            }
                            
                            output.write(buffer, 0, count)
                            onProgress(total)
                        }
                    }
                    
                    return total
                }
            } finally {
                connection.disconnect()
            }
        }
        
        throw IOException("Too many download redirects")
    }
    
    private companion object {
        const val TAG = "UpdateRepository"
        
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/NebulousPrime26/mileage-tracker/releases/latest"
        
        const val ASSET_PATH_PREFIX = "/NebulousPrime26/mileage-tracker/releases/download/"
        
        const val MAX_RELEASE_BYTES = 1_048_576L
        const val MAX_METADATA_BYTES = 16_384L
        const val MAX_APK_BYTES = 256L * 1024 * 1024
        
        val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
        
        val ALLOWED_HOSTS = setOf(
            "api.github.com",
            "github.com",
            "release-assets.githubusercontent.com",
            "objects.githubusercontent.com",
            "github-releases.githubusercontent.com",
        )
    }
}