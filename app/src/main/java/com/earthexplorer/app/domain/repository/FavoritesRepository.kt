package com.earthexplorer.app.domain.repository

import com.earthexplorer.app.domain.model.LocationEntry
import kotlinx.coroutines.flow.Flow

interface FavoritesRepository {
    val favorites: Flow<List<LocationEntry>>
    suspend fun addOrUpdate(entry: LocationEntry): Boolean
    suspend fun importEntries(entries: List<LocationEntry>): Int
    suspend fun remove(url: String)
    suspend fun toggle(entry: LocationEntry): Boolean
    suspend fun clearAll()
}
