package com.earthexplorer.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.earthexplorer.app.data.AppContainer
import com.earthexplorer.app.favorites.FavoritesViewModel
import com.earthexplorer.app.history.HistoryViewModel
import com.earthexplorer.app.presentation.explore.ExploreViewModel
import com.earthexplorer.app.settings.SettingsViewModel

class EarthViewModelFactory(
    private val container: AppContainer
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(ExploreViewModel::class.java) -> ExploreViewModel(
                favoritesRepository = container.favoritesRepository,
                historyRepository = container.historyRepository,
                aiConfigRepository = container.aiConfigRepository,
                aiClient = container.aiClient
            ) as T

            modelClass.isAssignableFrom(FavoritesViewModel::class.java) -> FavoritesViewModel(
                favoritesRepository = container.favoritesRepository
            ) as T

            modelClass.isAssignableFrom(HistoryViewModel::class.java) -> HistoryViewModel(
                historyRepository = container.historyRepository,
                favoritesRepository = container.favoritesRepository
            ) as T

            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
                settingsRepository = container.settingsRepository,
                historyRepository = container.historyRepository,
                favoritesRepository = container.favoritesRepository,
                aiConfigRepository = container.aiConfigRepository,
                aiClient = container.aiClient
            ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
