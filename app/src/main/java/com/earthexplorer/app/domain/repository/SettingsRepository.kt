package com.earthexplorer.app.domain.repository

import com.earthexplorer.app.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setAmoledTheme(enabled: Boolean)
    suspend fun setLandscapeExploration(enabled: Boolean)
    suspend fun setStartFullscreen(enabled: Boolean)
    suspend fun setKeepScreenAwake(enabled: Boolean)
    suspend fun setSoundFeedback(enabled: Boolean)
    suspend fun setHapticFeedback(enabled: Boolean)
}
