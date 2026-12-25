package com.earthexplorer.app.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.earthexplorer.app.ai.OpenAiCompatibleClient
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiProviderPreset
import com.earthexplorer.app.domain.model.AiTestResult
import com.earthexplorer.app.domain.model.AppSettings
import com.earthexplorer.app.domain.repository.AiConfigRepository
import com.earthexplorer.app.domain.repository.FavoritesRepository
import com.earthexplorer.app.domain.repository.HistoryRepository
import com.earthexplorer.app.domain.repository.SettingsRepository
import com.earthexplorer.app.storage.BackupCodec
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val favoritesRepository: FavoritesRepository,
    private val aiConfigRepository: AiConfigRepository,
    private val aiClient: OpenAiCompatibleClient
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSettings()
    )

    val aiConfig: StateFlow<AiConfig> = aiConfigRepository.config.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AiConfig()
    )

    private val _isTestingAi = MutableStateFlow(false)
    val isTestingAi: StateFlow<Boolean> = _isTestingAi.asStateFlow()

    private val _aiTestResult = MutableStateFlow<AiTestResult?>(null)
    val aiTestResult: StateFlow<AiTestResult?> = _aiTestResult.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    private val _fetchedModels = MutableStateFlow<List<String>>(emptyList())
    val fetchedModels: StateFlow<List<String>> = _fetchedModels.asStateFlow()

    private val _modelsFetchError = MutableStateFlow<String?>(null)
    val modelsFetchError: StateFlow<String?> = _modelsFetchError.asStateFlow()

    fun setAmoledTheme(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAmoledTheme(enabled) }
    }

    fun setLandscapeExploration(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setLandscapeExploration(enabled) }
    }

    fun setStartFullscreen(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setStartFullscreen(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setKeepScreenAwake(enabled) }
    }

    fun setSoundFeedback(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundFeedback(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticFeedback(enabled) }
    }

    fun setAiEnabled(enabled: Boolean) {
        viewModelScope.launch { aiConfigRepository.setEnabled(enabled) }
    }

    fun selectAiPreset(preset: AiProviderPreset) {
        _aiTestResult.value = null
        _fetchedModels.value = emptyList()
        _modelsFetchError.value = null
        viewModelScope.launch { aiConfigRepository.selectPreset(preset) }
    }

    fun setAiBaseUrl(url: String) {
        _aiTestResult.value = null
        _fetchedModels.value = emptyList()
        _modelsFetchError.value = null
        viewModelScope.launch { aiConfigRepository.setBaseUrl(url) }
    }

    fun setAiApiKey(key: String) {
        _aiTestResult.value = null
        _modelsFetchError.value = null
        viewModelScope.launch {
            runCatching { aiConfigRepository.setApiKey(key) }
                .onFailure {
                    _events.tryEmit("Could not securely save API key on this device.")
                }
        }
    }

    fun setAiModel(model: String) {
        _aiTestResult.value = null
        viewModelScope.launch { aiConfigRepository.setModel(model) }
    }

    fun setAiLanguage(language: String) {
        viewModelScope.launch { aiConfigRepository.setLanguage(language) }
    }

    fun clearAiApiKey() {
        _aiTestResult.value = null
        _fetchedModels.value = emptyList()
        _modelsFetchError.value = null
        viewModelScope.launch {
            aiConfigRepository.clearApiKey()
            _events.tryEmit("API key removed from device")
        }
    }

    fun testAiConnection() {
        val current = aiConfig.value
        if (_isTestingAi.value) return
        _isTestingAi.value = true
        _aiTestResult.value = null
        viewModelScope.launch {
            val result = aiClient.testConnection(current)
            _aiTestResult.value = result
            _isTestingAi.value = false
        }
    }

    fun fetchAiModels() {
        val current = aiConfig.value
        if (_isFetchingModels.value) return
        _isFetchingModels.value = true
        _modelsFetchError.value = null
        viewModelScope.launch {
            aiClient.fetchModels(current).fold(
                onSuccess = { models ->
                    _fetchedModels.value = models
                    _events.tryEmit("Loaded ${models.size} models from endpoint")
                },
                onFailure = { error ->
                    _modelsFetchError.value = error.message ?: "Unable to fetch models."
                }
            )
            _isFetchingModels.value = false
        }
    }

    fun previewResolvedEndpoint(baseUrl: String): String? = aiClient.resolveEndpoint(baseUrl)

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
            _events.tryEmit("Exploration history cleared")
        }
    }

    fun clearFavorites() {
        viewModelScope.launch {
            favoritesRepository.clearAll()
            _events.tryEmit("Favorites cleared")
        }
    }

    suspend fun buildBackupJson(): String {
        val favorites = favoritesRepository.favorites.first()
        val history = historyRepository.history.first()
        return BackupCodec.encodeBackup(favorites = favorites, history = history)
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            BackupCodec.decodeBackup(rawJson).fold(
                onSuccess = { payload ->
                    val addedFavs = favoritesRepository.importEntries(payload.favorites)
                    val addedHist = historyRepository.importEntries(payload.history)
                    _events.tryEmit("Imported $addedFavs favorite(s) and $addedHist history item(s)")
                },
                onFailure = { error ->
                    _events.tryEmit(error.message ?: "Invalid backup file.")
                }
            )
        }
    }

    fun notifyMessage(message: String) {
        _events.tryEmit(message)
    }

    fun notifyBrowsingDataCleared() {
        _events.tryEmit("Browsing cache, cookies, and storage cleared")
    }
}
