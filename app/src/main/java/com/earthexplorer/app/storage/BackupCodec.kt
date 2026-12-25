package com.earthexplorer.app.storage

import com.earthexplorer.app.domain.model.LocationEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * Versioned JSON backup codec for exporting and importing Favorites & History
 * using the zero-permission Storage Access Framework. Excludes API keys & secrets.
 */
object BackupCodec {
    private const val BACKUP_VERSION = 1
    const val MAX_BACKUP_BYTES = 2 * 1024 * 1024 // 2 MB hard safety cap

    data class BackupPayload(
        val favorites: List<LocationEntry>,
        val history: List<LocationEntry>
    )

    fun encodeBackup(
        favorites: List<LocationEntry>,
        history: List<LocationEntry>
    ): String {
        val root = JSONObject()
            .put("app", "EarthExplorer")
            .put("version", BACKUP_VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("favorites", JSONArray(LocalJsonCodec.encodeLocations(favorites)))
            .put("history", JSONArray(LocalJsonCodec.encodeLocations(history)))
        return root.toString(2)
    }

    fun decodeBackup(raw: String): Result<BackupPayload> = runCatching {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) {
            "Backup file is too large (max 2 MB)."
        }
        val root = JSONObject(raw)
        val version = root.optInt("version", 0)
        require(version in 1..BACKUP_VERSION) {
            "Unsupported backup format version."
        }
        val favoritesRaw = root.optJSONArray("favorites")?.toString()
        val historyRaw = root.optJSONArray("history")?.toString()
        val favorites = LocalJsonCodec.decodeLocations(favoritesRaw, maxEntries = 300)
        val history = LocalJsonCodec.decodeLocations(historyRaw, maxEntries = 200)
        BackupPayload(favorites = favorites, history = history)
    }
}
