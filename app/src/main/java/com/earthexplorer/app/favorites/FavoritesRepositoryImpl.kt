package com.earthexplorer.app.favorites

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.earthexplorer.app.data.MapCrunchUrlValidator
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.domain.repository.FavoritesRepository
import com.earthexplorer.app.storage.LocalJsonCodec
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class FavoritesRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : FavoritesRepository {

    override val favorites: Flow<List<LocationEntry>> = dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            LocalJsonCodec.decodeLocations(prefs[KEY_FAVORITES])
                .sortedByDescending { it.timestamp }
        }

    override suspend fun addOrUpdate(entry: LocationEntry): Boolean {
        val normalizedUrl = MapCrunchUrlValidator.normalizeUrl(entry.url) ?: return false
        val safeEntry = entry.copy(url = normalizedUrl)
        dataStore.edit { prefs ->
            val current = LocalJsonCodec.decodeLocations(prefs[KEY_FAVORITES])
                .filterNot { it.url == normalizedUrl }
            val updated = listOf(safeEntry) + current.take(MAX_FAVORITES - 1)
            prefs[KEY_FAVORITES] = LocalJsonCodec.encodeLocations(updated)
        }
        return true
    }

    override suspend fun importEntries(entries: List<LocationEntry>): Int {
        var added = 0
        dataStore.edit { prefs ->
            val current = LocalJsonCodec.decodeLocations(prefs[KEY_FAVORITES])
            val existingUrls = current.mapTo(HashSet()) { it.url }
            val validNew = entries.mapNotNull { entry ->
                val normalized = MapCrunchUrlValidator.normalizeUrl(entry.url) ?: return@mapNotNull null
                if (!existingUrls.add(normalized)) return@mapNotNull null
                entry.copy(url = normalized)
            }
            if (validNew.isNotEmpty()) {
                val merged = (validNew + current)
                    .sortedByDescending { it.timestamp }
                    .take(MAX_FAVORITES)
                prefs[KEY_FAVORITES] = LocalJsonCodec.encodeLocations(merged)
                added = validNew.size
            }
        }
        return added
    }

    override suspend fun remove(url: String) {
        val normalizedUrl = MapCrunchUrlValidator.normalizeUrl(url) ?: url
        dataStore.edit { prefs ->
            val current = LocalJsonCodec.decodeLocations(prefs[KEY_FAVORITES])
                .filterNot { it.url == normalizedUrl }
            prefs[KEY_FAVORITES] = LocalJsonCodec.encodeLocations(current)
        }
    }

    override suspend fun toggle(entry: LocationEntry): Boolean {
        val normalizedUrl = MapCrunchUrlValidator.normalizeUrl(entry.url) ?: return false
        var saved = false
        dataStore.edit { prefs ->
            val current = LocalJsonCodec.decodeLocations(prefs[KEY_FAVORITES])
            if (current.any { it.url == normalizedUrl }) {
                val filtered = current.filterNot { it.url == normalizedUrl }
                prefs[KEY_FAVORITES] = LocalJsonCodec.encodeLocations(filtered)
                saved = false
            } else {
                val safeEntry = entry.copy(url = normalizedUrl, timestamp = System.currentTimeMillis())
                val updated = listOf(safeEntry) + current.take(MAX_FAVORITES - 1)
                prefs[KEY_FAVORITES] = LocalJsonCodec.encodeLocations(updated)
                saved = true
            }
        }
        return saved
    }

    override suspend fun clearAll() {
        dataStore.edit { prefs ->
            prefs.remove(KEY_FAVORITES)
        }
    }

    private companion object {
        val KEY_FAVORITES = stringPreferencesKey("saved_favorites_json")
        const val MAX_FAVORITES = 300
    }
}
