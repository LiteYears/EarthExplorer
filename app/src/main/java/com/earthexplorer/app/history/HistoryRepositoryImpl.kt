package com.earthexplorer.app.history

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.earthexplorer.app.data.MapCrunchUrlValidator
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.domain.repository.HistoryRepository
import com.earthexplorer.app.storage.LocalJsonCodec
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class HistoryRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : HistoryRepository {

    override val history: Flow<List<LocationEntry>> = dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            LocalJsonCodec.decodeLocations(prefs[KEY_HISTORY])
                .sortedByDescending { it.timestamp }
        }

    override suspend fun recordVisit(entry: LocationEntry) {
        val normalizedUrl = MapCrunchUrlValidator.normalizeUrl(entry.url) ?: return
        // Avoid cluttering history with bare homepage refreshes unless it has a real address.
        if (normalizedUrl == MapCrunchUrlValidator.HOME_URL && entry.address.isBlank()) return

        val now = System.currentTimeMillis()
        dataStore.edit { prefs ->
            val current = LocalJsonCodec.decodeLocations(prefs[KEY_HISTORY])
            val latest = current.firstOrNull()

            // Deduplicate identical latest entry within a short window, enriching address if newly loaded.
            if (latest != null && latest.url == normalizedUrl && (now - latest.timestamp) < DEDUP_WINDOW_MS) {
                val mergedAddress = entry.address.ifBlank { latest.address }
                val mergedTitle = if (mergedAddress.isNotBlank()) mergedAddress else latest.title
                if (mergedAddress == latest.address && entry.countryCode == latest.countryCode) {
                    return@edit
                }
                val updatedLatest = latest.copy(
                    title = mergedTitle,
                    address = mergedAddress,
                    countryCode = entry.countryCode ?: latest.countryCode,
                    timestamp = now
                )
                val updated = listOf(updatedLatest) + current.drop(1)
                prefs[KEY_HISTORY] = LocalJsonCodec.encodeLocations(updated)
                return@edit
            }

            // Also avoid duplicate entries with the exact same URL anywhere in recent history by promoting it.
            val withoutDuplicate = current.filterNot { it.url == normalizedUrl }
            val newEntry = entry.copy(url = normalizedUrl, timestamp = now)
            val updated = listOf(newEntry) + withoutDuplicate.take(MAX_HISTORY - 1)
            prefs[KEY_HISTORY] = LocalJsonCodec.encodeLocations(updated)
        }
    }

    override suspend fun importEntries(entries: List<LocationEntry>): Int {
        var added = 0
        dataStore.edit { prefs ->
            val current = LocalJsonCodec.decodeLocations(prefs[KEY_HISTORY])
            val existingUrls = current.mapTo(HashSet()) { it.url }
            val validNew = entries.mapNotNull { entry ->
                val normalized = MapCrunchUrlValidator.normalizeUrl(entry.url) ?: return@mapNotNull null
                if (!existingUrls.add(normalized)) return@mapNotNull null
                entry.copy(url = normalized)
            }
            if (validNew.isNotEmpty()) {
                val merged = (validNew + current)
                    .sortedByDescending { it.timestamp }
                    .take(MAX_HISTORY)
                prefs[KEY_HISTORY] = LocalJsonCodec.encodeLocations(merged)
                added = validNew.size
            }
        }
        return added
    }

    override suspend fun remove(id: String) {
        dataStore.edit { prefs ->
            val current = LocalJsonCodec.decodeLocations(prefs[KEY_HISTORY])
                .filterNot { it.id == id }
            prefs[KEY_HISTORY] = LocalJsonCodec.encodeLocations(current)
        }
    }

    override suspend fun clearAll() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_HISTORY)
        }
    }

    private companion object {
        val KEY_HISTORY = stringPreferencesKey("exploration_history_json")
        const val MAX_HISTORY = 200
        const val DEDUP_WINDOW_MS = 3 * 60 * 1000L
    }
}
