package com.earthexplorer.app.domain.repository

import com.earthexplorer.app.domain.model.LocationEntry
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    val history: Flow<List<LocationEntry>>
    suspend fun recordVisit(entry: LocationEntry)
    suspend fun importEntries(entries: List<LocationEntry>): Int
    suspend fun remove(id: String)
    suspend fun clearAll()
}
