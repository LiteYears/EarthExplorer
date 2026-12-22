package com.earthexplorer.app.data

import android.content.Context
import com.earthexplorer.app.ai.AiConfigRepositoryImpl
import com.earthexplorer.app.ai.OpenAiCompatibleClient
import com.earthexplorer.app.domain.repository.AiConfigRepository
import com.earthexplorer.app.domain.repository.FavoritesRepository
import com.earthexplorer.app.domain.repository.HistoryRepository
import com.earthexplorer.app.domain.repository.SettingsRepository
import com.earthexplorer.app.favorites.FavoritesRepositoryImpl
import com.earthexplorer.app.history.HistoryRepositoryImpl
import com.earthexplorer.app.settings.SettingsRepositoryImpl
import com.earthexplorer.app.storage.earthExplorerDataStore
import com.earthexplorer.app.utils.NetworkMonitor

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.earthExplorerDataStore

    val favoritesRepository: FavoritesRepository by lazy { FavoritesRepositoryImpl(dataStore) }
    val historyRepository: HistoryRepository by lazy { HistoryRepositoryImpl(dataStore) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepositoryImpl(dataStore) }
    val aiConfigRepository: AiConfigRepository by lazy { AiConfigRepositoryImpl(dataStore) }
    val aiClient: OpenAiCompatibleClient by lazy { OpenAiCompatibleClient() }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(appContext) }
}
