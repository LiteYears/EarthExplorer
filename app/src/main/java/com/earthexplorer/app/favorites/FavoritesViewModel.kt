package com.earthexplorer.app.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val query: String = "",
    val allFavorites: List<LocationEntry> = emptyList(),
    val filteredFavorites: List<LocationEntry> = emptyList()
)

class FavoritesViewModel(
    private val favoritesRepository: FavoritesRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<FavoritesUiState> = combine(
        favoritesRepository.favorites,
        queryFlow
    ) { items, query ->
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            items
        } else {
            items.filter { entry ->
                entry.title.contains(trimmed, ignoreCase = true) ||
                    entry.address.contains(trimmed, ignoreCase = true) ||
                    entry.url.contains(trimmed, ignoreCase = true)
            }
        }
        FavoritesUiState(
            query = query,
            allFavorites = items,
            filteredFavorites = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FavoritesUiState()
    )

    fun updateQuery(query: String) {
        queryFlow.value = query
    }

    fun removeFavorite(url: String) {
        viewModelScope.launch {
            favoritesRepository.remove(url)
            _events.tryEmit("Removed from Favorites")
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            favoritesRepository.clearAll()
            _events.tryEmit("All favorites cleared")
        }
    }
}
