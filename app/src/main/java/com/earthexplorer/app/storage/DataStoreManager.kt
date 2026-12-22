package com.earthexplorer.app.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

val Context.earthExplorerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "earth_explorer_prefs"
)
