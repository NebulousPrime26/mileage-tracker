package com.nebulousprime26.mileage_tracker.feature.backup.data

import android.content.Context
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

import com.nebulousprime26.mileage_tracker.data.database.DatabaseProvider

private const val JSON_FORMAT_VERSION = 1

/** Serialises all trips and returns them encrypted, ready to write. */
suspend fun exportDb(context: Context): EncryptedBackup {
    val serialisedTrips = serialiseTrips(context)

    return BackupEncryption.encrypt(serialisedTrips)
}

private suspend fun serialiseTrips(context: Context): ByteArray {
    val trips = DatabaseProvider.getInstance(context).tripDao().getAll().first()

    val root = JSONObject().apply {
        put("formatVersion", JSON_FORMAT_VERSION)
        put("trips", JSONArray(trips.map { it.toJson() }))
    }

    return root.toString().toByteArray(Charsets.UTF_8)
}