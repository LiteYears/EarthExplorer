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

enum class FavoritesSortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    NAME("A–Z")
}

data class FavoritesUiState(
    val query: String = "",
    val sortOrder: FavoritesSortOrder = FavoritesSortOrder.NEWEST,
    val allFavorites: List<LocationEntry> = emptyList(),
    val filteredFavorites: List<LocationEntry> = emptyList()
)

class FavoritesViewModel(
    private val favoritesRepository: FavoritesRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val sortFlow = MutableStateFlow(FavoritesSortOrder.NEWEST)
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<FavoritesUiState> = combine(
        favoritesRepository.favorites,
        queryFlow,
        sortFlow
    ) { items, query, sortOrder ->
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
        val sorted = when (sortOrder) {
            FavoritesSortOrder.NEWEST -> filtered.sortedByDescending { it.timestamp }
            FavoritesSortOrder.OLDEST -> filtered.sortedBy { it.timestamp }
            FavoritesSortOrder.NAME -> filtered.sortedBy { it.title.lowercase() }
        }
        FavoritesUiState(
            query = query,
            sortOrder = sortOrder,
            allFavorites = items,
            filteredFavorites = sorted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FavoritesUiState()
    )

    fun updateQuery(query: String) {
        queryFlow.value = query
    }

    fun setSortOrder(order: FavoritesSortOrder) {
        sortFlow.value = order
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
