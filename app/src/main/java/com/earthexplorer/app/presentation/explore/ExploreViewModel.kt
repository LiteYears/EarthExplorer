package com.earthexplorer.app.presentation.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.earthexplorer.app.ai.OpenAiCompatibleClient
import com.earthexplorer.app.data.MapCrunchUrlValidator
import com.earthexplorer.app.domain.model.AiChatMessage
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiGuideResponse
import com.earthexplorer.app.domain.model.AiGuideUiStatus
import com.earthexplorer.app.domain.model.LocationEntry
import com.earthexplorer.app.domain.model.MapCrunchSnapshot
import com.earthexplorer.app.domain.model.ViewMetadata
import com.earthexplorer.app.domain.repository.AiConfigRepository
import com.earthexplorer.app.domain.repository.FavoritesRepository
import com.earthexplorer.app.domain.repository.HistoryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExploreViewModel(
    private val favoritesRepository: FavoritesRepository,
    private val historyRepository: HistoryRepository,
    private val aiConfigRepository: AiConfigRepository,
    private val aiClient: OpenAiCompatibleClient
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val events = _events.asSharedFlow()

    private val _isFullscreen = MutableStateFlow(false)
    val isFullscreen: StateFlow<Boolean> = _isFullscreen.asStateFlow()

    private val _showDiscoverySheet = MutableStateFlow(false)
    val showDiscoverySheet: StateFlow<Boolean> = _showDiscoverySheet.asStateFlow()

    private val _showAiSheet = MutableStateFlow(false)
    val showAiSheet: StateFlow<Boolean> = _showAiSheet.asStateFlow()

    private val _aiMetadata = MutableStateFlow(ViewMetadata())
    val aiMetadata: StateFlow<ViewMetadata> = _aiMetadata.asStateFlow()

    private val _aiStatus = MutableStateFlow<AiGuideUiStatus>(AiGuideUiStatus.Idle)
    val aiStatus: StateFlow<AiGuideUiStatus> = _aiStatus.asStateFlow()

    private val _aiFollowUps = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiFollowUps: StateFlow<List<AiChatMessage>> = _aiFollowUps.asStateFlow()

    private val _isAskingFollowUp = MutableStateFlow(false)
    val isAskingFollowUp: StateFlow<Boolean> = _isAskingFollowUp.asStateFlow()

    val aiConfig: StateFlow<AiConfig> = aiConfigRepository.config.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AiConfig()
    )

    private val explanationCache = object : LinkedHashMap<String, AiGuideResponse>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AiGuideResponse>?): Boolean =
            size > 20
    }
    private var activeAiJob: Job? = null
    private var activeFollowUpJob: Job? = null

    val favoriteUrls: StateFlow<Set<String>> = favoritesRepository.favorites
        .map { list -> list.mapTo(mutableSetOf()) { it.url } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptySet()
        )

    val recentFavorites: StateFlow<List<LocationEntry>> = favoritesRepository.favorites
        .map { it.take(10) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val recentHistory: StateFlow<List<LocationEntry>> = historyRepository.history
        .map { it.take(10) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun setFullscreen(enabled: Boolean) {
        _isFullscreen.value = enabled
    }

    fun toggleFullscreen() {
        _isFullscreen.value = !_isFullscreen.value
    }

    fun setDiscoverySheetVisible(visible: Boolean) {
        _showDiscoverySheet.value = visible
    }

    fun beginReadingAiMetadata() {
        activeFollowUpJob?.cancel()
        _isAskingFollowUp.value = false
        _showAiSheet.value = true
        _aiStatus.value = AiGuideUiStatus.ReadingMetadata
        _aiFollowUps.value = emptyList()
    }

    fun dismissAiSheet() {
        _showAiSheet.value = false
    }

    fun explainWithMetadata(metadata: ViewMetadata, forceRegenerate: Boolean = false) {
        _aiMetadata.value = metadata
        activeAiJob?.cancel()
        activeFollowUpJob?.cancel()
        _isAskingFollowUp.value = false
        activeAiJob = viewModelScope.launch {
            val config = aiConfigRepository.config.first()
            if (!config.isConfigured) {
                _aiStatus.value = AiGuideUiStatus.NeedsConfiguration
                return@launch
            }

            val cacheKey = buildCacheKey(metadata, config)
            if (!forceRegenerate && cacheKey != null) {
                val cached = explanationCache[cacheKey]
                if (cached != null) {
                    _aiStatus.value = AiGuideUiStatus.Success(cached)
                    return@launch
                }
            }

            _aiFollowUps.value = emptyList()
            _aiStatus.value = AiGuideUiStatus.Generating
            val result = aiClient.explainLocation(config, metadata)
            result.fold(
                onSuccess = { response ->
                    if (cacheKey != null) {
                        explanationCache[cacheKey] = response
                    }
                    _aiStatus.value = AiGuideUiStatus.Success(response)
                },
                onFailure = { error ->
                    _aiStatus.value = AiGuideUiStatus.Error(
                        error.message ?: "Unable to reach the configured AI endpoint."
                    )
                }
            )
        }
    }

    fun askAiFollowUp(question: String) {
        val currentSuccess = _aiStatus.value as? AiGuideUiStatus.Success ?: return
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _isAskingFollowUp.value) return

        val previousHistory = _aiFollowUps.value
        _aiFollowUps.value = previousHistory + AiChatMessage(isUser = true, content = trimmed)
        _isAskingFollowUp.value = true

        activeFollowUpJob?.cancel()
        activeFollowUpJob = viewModelScope.launch {
            val config = aiConfigRepository.config.first()
            if (!config.isConfigured) {
                _isAskingFollowUp.value = false
                _aiStatus.value = AiGuideUiStatus.NeedsConfiguration
                return@launch
            }
            val result = aiClient.askFollowUp(
                config = config,
                metadata = _aiMetadata.value,
                initialExplanation = currentSuccess.response.content,
                history = previousHistory,
                question = trimmed
            )
            _isAskingFollowUp.value = false
            result.fold(
                onSuccess = { response ->
                    _aiFollowUps.value = _aiFollowUps.value + AiChatMessage(
                        isUser = false,
                        content = response.content
                    )
                },
                onFailure = { error ->
                    _events.tryEmit(error.message ?: "Follow-up request failed.")
                }
            )
        }
    }

    private fun buildCacheKey(metadata: ViewMetadata, config: AiConfig): String? {
        val base = metadata.effectiveUrl.ifBlank { metadata.displayPlace }
        if (base.isBlank() || base == "Current Street View") return null
        return "$base|${metadata.address}|${metadata.captureDate}|${config.baseUrl}|${config.model}|${config.language}"
    }

    fun recordVisit(snapshot: MapCrunchSnapshot) {
        val targetUrl = snapshot.permalink.ifBlank { snapshot.pageUrl }
        val entry = MapCrunchUrlValidator.buildLocationEntry(
            url = targetUrl,
            address = snapshot.address,
            activeCountries = snapshot.activeCountries
        ) ?: return

        viewModelScope.launch {
            historyRepository.recordVisit(entry)
        }
    }

    fun toggleFavorite(snapshot: MapCrunchSnapshot) {
        val targetUrl = snapshot.permalink.ifBlank { snapshot.pageUrl }
        val entry = MapCrunchUrlValidator.buildLocationEntry(
            url = targetUrl,
            address = snapshot.address,
            activeCountries = snapshot.activeCountries
        )
        if (entry == null) {
            emitMessage("Wait for a location to finish loading before saving.")
            return
        }

        viewModelScope.launch {
            val saved = favoritesRepository.toggle(entry)
            _events.tryEmit(
                if (saved) "Saved to Favorites" else "Removed from Favorites"
            )
        }
    }

    fun emitMessage(message: String) {
        _events.tryEmit(message)
    }
}
