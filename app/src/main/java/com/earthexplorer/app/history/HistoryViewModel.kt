package com.earthexplorer.app.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.domain.repository.FavoritesRepository
import com.earthexplorer.app.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val query: String = "",
    val entries: List<LocationEntry> = emptyList(),
    val filteredEntries: List<LocationEntry> = emptyList(),
    val favoriteUrls: Set<String> = emptySet(),
    val uniqueCountriesCount: Int = 0
)

class HistoryViewModel(
    private val historyRepository: HistoryRepository,
    private val favoritesRepository: FavoritesRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.history,
        favoritesRepository.favorites,
        queryFlow
    ) { history, favorites, query ->
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            history
        } else {
            history.filter { entry ->
                entry.title.contains(trimmed, ignoreCase = true) ||
                    entry.address.contains(trimmed, ignoreCase = true) ||
                    entry.url.contains(trimmed, ignoreCase = true)
            }
        }
        val countries = buildSet {
            history.forEach { it.countryCode?.let(::add) }
            favorites.forEach { it.countryCode?.let(::add) }
        }
        HistoryUiState(
            query = query,
            entries = history,
            filteredEntries = filtered,
            favoriteUrls = favorites.mapTo(mutableSetOf()) { it.url },
            uniqueCountriesCount = countries.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HistoryUiState()
    )

    fun updateQuery(query: String) {
        queryFlow.value = query
    }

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
