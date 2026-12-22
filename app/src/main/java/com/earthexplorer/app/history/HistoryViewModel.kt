package com.earthexplorer.app.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.domain.repository.FavoritesRepository
import com.earthexplorer.app.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val entries: List<LocationEntry> = emptyList(),
    val favoriteUrls: Set<String> = emptySet()
)

class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    private val favoritesRepository: FavoritesRepository
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.history,
        favoritesRepository.favorites
    ) { history, favorites ->
        HistoryUiState(
            entries = history,
            favoriteUrls = favorites.mapTo(mutableSetOf()) { it.url }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HistoryUiState()
    )

    fun toggleFavorite(entry: LocationEntry) {
        viewModelScope.launch {
            val saved = favoritesRepository.toggle(entry)
            _events.tryEmit(if (saved) "Saved to Favorites" else "Removed from Favorites")
        }
    }

    fun removeEntry(id: String) {
        viewModelScope.launch {
            historyRepository.remove(id)
            _events.tryEmit("History entry removed")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
            _events.tryEmit("Exploration history cleared")
        }
    }
}
