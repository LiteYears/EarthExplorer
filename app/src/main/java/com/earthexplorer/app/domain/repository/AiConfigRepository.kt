package com.earthexplorer.app.domain.repository

import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiProviderPreset
import kotlinx.coroutines.flow.Flow

interface AiConfigRepository {
    val config: Flow<AiConfig>
    suspend fun setEnabled(enabled: Boolean)
    suspend fun selectPreset(preset: AiProviderPreset)
    suspend fun setBaseUrl(url: String)
    suspend fun setApiKey(key: String)
    suspend fun setModel(model: String)
    suspend fun setLanguage(language: String)
    suspend fun clearApiKey()
}
