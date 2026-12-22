package com.earthexplorer.app.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.earthexplorer.app.domain.model.AppSettings
import com.earthexplorer.app.domain.repository.SettingsRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

class SettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            AppSettings(
                amoledTheme = prefs[KEY_AMOLED] ?: true,
                landscapeExploration = prefs[KEY_LANDSCAPE] ?: false,
                startFullscreen = prefs[KEY_START_FULLSCREEN] ?: false,
                keepScreenAwake = prefs[KEY_KEEP_AWAKE] ?: true,
                soundFeedback = prefs[KEY_SOUND] ?: false,
                hapticFeedback = prefs[KEY_HAPTIC] ?: true
            )
        }

    override suspend fun setAmoledTheme(enabled: Boolean) {
        dataStore.edit { it[KEY_AMOLED] = enabled }
    }

    override suspend fun setLandscapeExploration(enabled: Boolean) {
        dataStore.edit { it[KEY_LANDSCAPE] = enabled }
    }

    override suspend fun setStartFullscreen(enabled: Boolean) {
        dataStore.edit { it[KEY_START_FULLSCREEN] = enabled }
    }

    override suspend fun setKeepScreenAwake(enabled: Boolean) {
        dataStore.edit { it[KEY_KEEP_AWAKE] = enabled }
    }

    override suspend fun setSoundFeedback(enabled: Boolean) {
        dataStore.edit { it[KEY_SOUND] = enabled }
    }

    override suspend fun setHapticFeedback(enabled: Boolean) {
        dataStore.edit { it[KEY_HAPTIC] = enabled }
    }

    private companion object {
        val KEY_AMOLED = booleanPreferencesKey("pref_amoled_theme")
        val KEY_LANDSCAPE = booleanPreferencesKey("pref_landscape_exploration")
        val KEY_START_FULLSCREEN = booleanPreferencesKey("pref_start_fullscreen")
        val KEY_KEEP_AWAKE = booleanPreferencesKey("pref_keep_screen_awake")
        val KEY_SOUND = booleanPreferencesKey("pref_sound_feedback")
        val KEY_HAPTIC = booleanPreferencesKey("pref_haptic_feedback")
    }
}
