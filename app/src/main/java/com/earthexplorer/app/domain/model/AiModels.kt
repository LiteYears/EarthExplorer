package com.earthexplorer.app.domain.model

enum class AiProviderPreset(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
    val keyHint: String
) {
    NVIDIA(
        id = "nvidia",
        displayName = "NVIDIA NIM",
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        defaultModel = "meta/llama-3.3-70b-instruct",
        suggestedModels = listOf(
            "meta/llama-3.3-70b-instruct",
            "openai/gpt-oss-120b",
            "deepseek-ai/deepseek-v4-flash",
            "nvidia/nemotron-3.5-lightning-30b-a3b"
        ),
        keyHint = "nvapi-…"
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4.1-mini", "gpt-4o"),
        keyHint = "sk-…"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "meta-llama/llama-3.3-70b-instruct:free",
        suggestedModels = listOf(
            "meta-llama/llama-3.3-70b-instruct:free",
            "openai/gpt-4o-mini",
            "google/gemini-2.0-flash-001"
        ),
        keyHint = "sk-or-…"
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        suggestedModels = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant"),
        keyHint = "gsk_…"
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom",
        defaultBaseUrl = "https://",
        defaultModel = "",
        suggestedModels = emptyList(),
        keyHint = "API key (Bearer token)"
    );

    companion object {
        fun fromId(id: String?): AiProviderPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NVIDIA
    }
}

data class AiConfig(
    val enabled: Boolean = true,
    val provider: AiProviderPreset = AiProviderPreset.NVIDIA,
    val baseUrl: String = AiProviderPreset.NVIDIA.defaultBaseUrl,
    val apiKey: String = "",
    val model: String = AiProviderPreset.NVIDIA.defaultModel,
    val language: String = "English"
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() &&
            baseUrl.trim().startsWith("https://", ignoreCase = true) &&
            apiKey.isNotBlank() &&
            model.isNotBlank()

    val canFetchModels: Boolean
        get() = baseUrl.isNotBlank() &&
            baseUrl.trim().startsWith("https://", ignoreCase = true) &&
            apiKey.isNotBlank()

    companion object {
        val supportedLanguages: List<String> = listOf("English", "Français", "العربية", "Español", "Deutsch")
    }
}

data class ViewMetadata(
    val pageUrl: String = "",
    val permalink: String = "",
    val address: String = "",
    val locationDescription: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val heading: Double? = null,
    val pitch: Double? = null,
    val zoom: Double? = null,
    val panoId: String = "",
    val captureDate: String = "",
    val copyright: String = "",
    val isViewOfTheDay: Boolean = false,
    val viewOfTheDayTitle: String = "",
    val viewOfTheDayDate: String = "",
    val discoveredBy: String = "",
    val activeCountries: Set<String> = emptySet(),
    val isStealth: Boolean = false,
    val isUrban: Boolean = false,
    val isIndoor: Boolean = false
) {
    val effectiveUrl: String
        get() = permalink.ifBlank { pageUrl }

    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null

    val formattedCoordinates: String?
        get() = if (latitude != null && longitude != null) {
            "%.5f, %.5f".format(java.util.Locale.US, latitude, longitude)
        } else {
            null
        }

    val displayPlace: String
        get() = when {
            address.isNotBlank() -> address
            locationDescription.isNotBlank() -> locationDescription
            hasCoordinates -> formattedCoordinates.orEmpty()
            else -> "Current Street View"
        }
}

data class AiChatMessage(
    val isUser: Boolean,
    val content: String
)

data class AiGuideResponse(
    val content: String,
    val modelUsed: String,
    val latencyMs: Long,
    val generatedAtMillis: Long = System.currentTimeMillis()
)

sealed interface AiGuideUiStatus {
    data object Idle : AiGuideUiStatus
    data object ReadingMetadata : AiGuideUiStatus
    data object NeedsConfiguration : AiGuideUiStatus
    data object Generating : AiGuideUiStatus
    data class Success(val response: AiGuideResponse) : AiGuideUiStatus
    data class Error(val message: String) : AiGuideUiStatus
}

data class AiTestResult(
    val success: Boolean,
    val message: String,
    val latencyMs: Long? = null
)
