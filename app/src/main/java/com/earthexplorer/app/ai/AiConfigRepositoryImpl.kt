package com.earthexplorer.app.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiProviderPreset
import com.earthexplorer.app.domain.repository.AiConfigRepository
import com.earthexplorer.app.storage.SecureKeyStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class AiConfigRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : AiConfigRepository {

    override val config: Flow<AiConfig> = dataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .onEach { prefs ->
            // Transparently upgrade any legacy plaintext API key to Keystore-encrypted storage
            val rawKey = prefs[KEY_API_KEY]
            if (!rawKey.isNullOrBlank() && !SecureKeyStore.isEncrypted(rawKey)) {
                runCatching {
                    val encrypted = SecureKeyStore.encrypt(rawKey)
                    dataStore.edit { mutable ->
                        if (mutable[KEY_API_KEY] == rawKey) {
                            mutable[KEY_API_KEY] = encrypted
                        }
                    }
                }
            }
        }
        .map { prefs ->
            val preset = AiProviderPreset.fromId(prefs[KEY_PROVIDER])
            AiConfig(
                enabled = prefs[KEY_ENABLED] ?: true,
                provider = preset,
                baseUrl = prefs[KEY_BASE_URL] ?: preset.defaultBaseUrl,
                apiKey = SecureKeyStore.decrypt(prefs[KEY_API_KEY]),
                model = prefs[KEY_MODEL] ?: preset.defaultModel,
                language = prefs[KEY_LANGUAGE] ?: "English"
            )
        }

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_ENABLED] = enabled }
    }

    override suspend fun selectPreset(preset: AiProviderPreset) {
        dataStore.edit { prefs ->
            prefs[KEY_PROVIDER] = preset.id
            if (preset != AiProviderPreset.CUSTOM) {
                prefs[KEY_BASE_URL] = preset.defaultBaseUrl
                prefs[KEY_MODEL] = preset.defaultModel
            }
        }
    }

    override suspend fun setBaseUrl(url: String) {
        dataStore.edit { it[KEY_BASE_URL] = url.trim() }
    }

    override suspend fun setApiKey(key: String) {
        val trimmed = key.trim()
        dataStore.edit { prefs ->
            if (trimmed.isEmpty()) {
                prefs.remove(KEY_API_KEY)
            } else {
                prefs[KEY_API_KEY] = SecureKeyStore.encrypt(trimmed)
            }
        }
    }

    override suspend fun setModel(model: String) {
        dataStore.edit { it[KEY_MODEL] = model.trim() }
    }

    override suspend fun setLanguage(language: String) {
        dataStore.edit { it[KEY_LANGUAGE] = language }
    }

    override suspend fun clearApiKey() {
        dataStore.edit { it.remove(KEY_API_KEY) }
    }

    private companion object {
        val KEY_ENABLED = booleanPreferencesKey("ai_enabled")
        val KEY_PROVIDER = stringPreferencesKey("ai_provider_preset")
        val KEY_BASE_URL = stringPreferencesKey("ai_base_url")
        val KEY_API_KEY = stringPreferencesKey("ai_api_key")
        val KEY_MODEL = stringPreferencesKey("ai_model")
        val KEY_LANGUAGE = stringPreferencesKey("ai_language")
    }
}
