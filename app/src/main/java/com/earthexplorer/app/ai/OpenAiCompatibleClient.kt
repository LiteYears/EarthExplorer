package com.earthexplorer.app.ai

import com.earthexplorer.app.data.CountryCatalog
import com.earthexplorer.app.domain.model.AiChatMessage
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiGuideResponse
import com.earthexplorer.app.domain.model.AiTestResult
import com.earthexplorer.app.domain.model.ViewMetadata
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight zero-dependency OpenAI-compatible Chat Completions client
 * supporting NVIDIA NIM, OpenAI, OpenRouter, Groq, and custom HTTPS endpoints,
 * including reasoning/thinking models (Nemotron, DeepSeek, o-series, QwQ) and live model listing.
 */
class OpenAiCompatibleClient {

    suspend fun explainLocation(
        config: AiConfig,
        metadata: ViewMetadata
    ): Result<AiGuideResponse> = withContext(Dispatchers.IO) {
        val systemPrompt = buildSystemPrompt(config.language)
        val userPrompt = buildLocationPrompt(metadata)
        val messages = JSONArray()
            .put(messageJson("system", systemPrompt))
            .put(messageJson("user", userPrompt))

        executeChatWithCompatibilityFallbacks(
            config = config,
            messages = messages,
            maxTokens = EXPLAIN_MAX_TOKENS,
            temperature = 0.55,
            timeoutMs = EXPLAIN_TIMEOUT_MS,
            allowReasoningOnlySuccess = false
        )
    }

    suspend fun askFollowUp(
        config: AiConfig,
        metadata: ViewMetadata,
        initialExplanation: String,
        history: List<AiChatMessage>,
        question: String
    ): Result<AiGuideResponse> = withContext(Dispatchers.IO) {
        val messages = JSONArray()
            .put(messageJson("system", buildSystemPrompt(config.language)))
            .put(messageJson("user", buildLocationPrompt(metadata)))
            .put(messageJson("assistant", initialExplanation))

        history.takeLast(6).forEach { msg ->
            messages.put(messageJson(if (msg.isUser) "user" else "assistant", msg.content))
        }
        messages.put(messageJson("user", question.trim()))

        executeChatWithCompatibilityFallbacks(
            config = config,
            messages = messages,
            maxTokens = FOLLOW_UP_MAX_TOKENS,
            temperature = 0.6,
            timeoutMs = EXPLAIN_TIMEOUT_MS,
            allowReasoningOnlySuccess = false
        )
    }

    suspend fun testConnection(config: AiConfig): AiTestResult = withContext(Dispatchers.IO) {
        val messages = JSONArray()
            .put(messageJson("user", "Reply with only: OK"))
        val result = executeChatWithCompatibilityFallbacks(
            config = config,
            messages = messages,
            maxTokens = TEST_MAX_TOKENS,
            temperature = 0.0,
            timeoutMs = TEST_TIMEOUT_MS,
            allowReasoningOnlySuccess = true
        )
        result.fold(
            onSuccess = { response ->
                AiTestResult(
                    success = true,
                    message = if (response.content.startsWith(REASONING_VERIFIED_PREFIX)) {
                        "Connected to ${response.modelUsed} in ${response.latencyMs} ms (reasoning model active)"
                    } else {
                        "Connected to ${response.modelUsed} in ${response.latencyMs} ms"
                    },
                    latencyMs = response.latencyMs
                )
            },
            onFailure = { error ->
                AiTestResult(
                    success = false,
                    message = error.message ?: "Connection failed."
                )
            }
        )
    }

    /**
     * Fetches the live model list from an OpenAI-compatible GET /models endpoint.
     */
    suspend fun fetchModels(config: AiConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        val endpoint = resolveModelsEndpoint(config.baseUrl)
            ?: return@withContext Result.failure(
                IllegalArgumentException("Enter a valid HTTPS API base URL first.")
            )

        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Add your API key first to load available models.")
            )
        }

        var connection: HttpURLConnection? = null
        try {
            if (!isPublicHost(endpoint)) {
                return@withContext Result.failure(
                    IllegalArgumentException("For security, private, local, or reserved network endpoints are blocked.")
                )
            }
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = TEST_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
                setRequestProperty("User-Agent", USER_AGENT)
                applyProviderHeaders(this, endpoint)
            }

            val code = connection.responseCode
            if (code in 300..399) {
                return@withContext Result.failure(
                    IllegalStateException("Endpoint attempted a redirect ($code). Use the final HTTPS API base URL directly.")
                )
            }
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = readStreamBounded(stream, MAX_RESPONSE_BYTES)

            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException(formatHttpError(code, body)))
            }

            val json = JSONObject(body)
            val data = json.optJSONArray("data")
                ?: return@withContext Result.failure(
                    IllegalStateException("Endpoint did not return a standard /models list.")
                )

            val models = buildList {
                for (i in 0 until data.length()) {
                    val item = data.optJSONObject(i) ?: continue
                    val id = item.optString("id").trim()
                    if (id.isNotEmpty()) add(id)
                }
            }.distinct().sortedBy { it.lowercase(Locale.US) }

            if (models.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("No models were returned by this endpoint.")
                )
            }

            Result.success(models)
        } catch (_: SocketTimeoutException) {
            Result.failure(IllegalStateException("Timed out while loading models. Retry shortly."))
        } catch (_: UnknownHostException) {
            Result.failure(IllegalStateException("Could not resolve API host. Check your base URL and internet."))
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(t.message?.takeIf { it.isNotBlank() } ?: "Could not fetch models.")
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun executeChatWithCompatibilityFallbacks(
        config: AiConfig,
        messages: JSONArray,
        maxTokens: Int,
        temperature: Double,
        timeoutMs: Int,
        allowReasoningOnlySuccess: Boolean
    ): Result<AiGuideResponse> {
        val endpoint = resolveEndpoint(config.baseUrl)
            ?: return Result.failure(
                IllegalArgumentException(
                    "Enter a valid HTTPS API base URL (for example https://integrate.api.nvidia.com/v1)."
                )
            )
        if (config.apiKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Add your API key in Settings first."))
        }
        if (config.model.isBlank()) {
            return Result.failure(
                IllegalArgumentException("Enter a model ID in Settings (for example meta/llama-3.3-70b-instruct).")
            )
        }

        val modelId = config.model.trim()
        val isNvidia = endpoint.contains("nvidia.com", ignoreCase = true)
        val prefersCompletionTokens = isOpenAiReasoningSeries(modelId)

        var options = RequestOptions(
            maxTokens = maxTokens,
            useMaxCompletionTokens = prefersCompletionTokens,
            includeTemperature = !prefersCompletionTokens,
            disableThinking = false
        )

        var lastOutcome = executeSingleRequest(endpoint, config, messages, temperature, timeoutMs, options, allowReasoningOnlySuccess)

        // Retry seamlessly if a reasoning model exhausted its token budget before emitting final content
        if (lastOutcome is CallOutcome.EmptyReasoningExhausted) {
            options = options.copy(
                maxTokens = if (allowReasoningOnlySuccess) RETRY_TEST_MAX_TOKENS else RETRY_EXPLAIN_MAX_TOKENS,
                disableThinking = isNvidia
            )
            lastOutcome = executeSingleRequest(endpoint, config, messages, temperature, timeoutMs, options, allowReasoningOnlySuccess)
            if (lastOutcome is CallOutcome.EmptyReasoningExhausted && isNvidia && options.disableThinking) {
                // If endpoint rejected or ignored thinking flag, try once more with higher token budget only
                options = options.copy(disableThinking = false, maxTokens = RETRY_EXPLAIN_MAX_TOKENS)
                lastOutcome = executeSingleRequest(endpoint, config, messages, temperature, timeoutMs, options, allowReasoningOnlySuccess)
            }
        }

        // Retry seamlessly on HTTP 400 parameter incompatibilities (max_tokens / temperature / chat_template_kwargs)
        if (lastOutcome is CallOutcome.HttpFailure && lastOutcome.code == 400) {
            val lower = lastOutcome.rawBody.lowercase(Locale.US)
            val needsCompletionTokens = !options.useMaxCompletionTokens &&
                lower.contains("max_tokens") &&
                lower.contains("max_completion_tokens")
            val needsNoTemperature = options.includeTemperature && lower.contains("temperature")
            val needsNoThinkingFlag = options.disableThinking &&
                (lower.contains("chat_template_kwargs") || lower.contains("extra") || lower.contains("unknown"))

            if (needsCompletionTokens || needsNoTemperature || needsNoThinkingFlag) {
                options = options.copy(
                    useMaxCompletionTokens = options.useMaxCompletionTokens || needsCompletionTokens,
                    includeTemperature = options.includeTemperature && !needsNoTemperature,
                    disableThinking = options.disableThinking && !needsNoThinkingFlag
                )
                lastOutcome = executeSingleRequest(endpoint, config, messages, temperature, timeoutMs, options, allowReasoningOnlySuccess)
            }
        }

        return when (lastOutcome) {
            is CallOutcome.Success -> Result.success(lastOutcome.response)
            is CallOutcome.EmptyReasoningExhausted -> Result.failure(
                IllegalStateException(
                    "This reasoning model used its entire token budget thinking before writing a reply. Try a faster instruct model (like meta/llama-3.3-70b-instruct) or retry."
                )
            )
            is CallOutcome.HttpFailure -> Result.failure(
                IllegalStateException(formatHttpError(lastOutcome.code, lastOutcome.rawBody))
            )
            is CallOutcome.GenericFailure -> Result.failure(IllegalStateException(lastOutcome.message))
        }
    }

    private fun executeSingleRequest(
        endpoint: String,
        config: AiConfig,
        messages: JSONArray,
        temperature: Double,
        timeoutMs: Int,
        options: RequestOptions,
        allowReasoningOnlySuccess: Boolean
    ): CallOutcome {
        val startedAt = System.currentTimeMillis()
        var connection: HttpURLConnection? = null
        return try {
            val payload = JSONObject()
                .put("model", config.model.trim())
                .put("messages", messages)
                .put("stream", false)

            if (options.useMaxCompletionTokens) {
                payload.put("max_completion_tokens", options.maxTokens)
            } else {
                payload.put("max_tokens", options.maxTokens)
            }
            if (options.includeTemperature) {
                payload.put("temperature", temperature)
            }
            if (options.disableThinking) {
                payload.put("chat_template_kwargs", JSONObject().put("thinking", false))
            }

            if (!isPublicHost(endpoint)) {
                return CallOutcome.GenericFailure(
                    "For security, private, local, or reserved network endpoints are blocked."
                )
            }

            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
                setRequestProperty("User-Agent", USER_AGENT)
                applyProviderHeaders(this, endpoint)
            }

            OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            if (code in 300..399) {
                return CallOutcome.GenericFailure(
                    "Endpoint attempted a redirect ($code). Use the final HTTPS API base URL directly so your API key is never forwarded."
                )
            }
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = readStreamBounded(stream, MAX_RESPONSE_BYTES)

            if (code !in 200..299) {
                return CallOutcome.HttpFailure(code, body)
            }

            val json = JSONObject(body)
            val choices = json.optJSONArray("choices")
            val firstChoice = choices?.optJSONObject(0)
            val finishReason = firstChoice?.optString("finish_reason").orEmpty()
            val message = firstChoice?.optJSONObject("message")

            val rawContent = extractText(message?.opt("content"))
            val cleanedContent = stripThinkingBlocks(rawContent).trim()
            val reasoningContent = extractReasoningText(message).trim()
            val refusal = message?.optString("refusal")?.takeIf { it.isNotBlank() && it != "null" }
            val returnedModel = json.optString("model").ifBlank { config.model.trim() }
            val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

            if (cleanedContent.isNotEmpty()) {
                return CallOutcome.Success(
                    AiGuideResponse(
                        content = cleanedContent,
                        modelUsed = returnedModel,
                        latencyMs = latency
                    )
                )
            }

            if (allowReasoningOnlySuccess && reasoningContent.isNotEmpty()) {
                return CallOutcome.Success(
                    AiGuideResponse(
                        content = REASONING_VERIFIED_PREFIX,
                        modelUsed = returnedModel,
                        latencyMs = latency
                    )
                )
            }

            if (refusal != null) {
                return CallOutcome.GenericFailure("Model refused request: $refusal")
            }

            if (finishReason.equals("length", ignoreCase = true) || reasoningContent.isNotEmpty()) {
                return CallOutcome.EmptyReasoningExhausted
            }

            CallOutcome.GenericFailure(
                "The API returned an empty response. Try tapping Fetch Models to pick an active instruct model."
            )
        } catch (_: SocketTimeoutException) {
            CallOutcome.GenericFailure(
                "Request timed out. The API model may be cold-starting or under load — retry or pick a faster model."
            )
        } catch (_: UnknownHostException) {
            CallOutcome.GenericFailure(
                "Could not resolve API host. Check your internet connection and base URL."
            )
        } catch (t: Throwable) {
            CallOutcome.GenericFailure(
                t.message?.takeIf { it.isNotBlank() } ?: "Unexpected network error."
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun applyProviderHeaders(connection: HttpURLConnection, endpoint: String) {
        if (endpoint.contains("openrouter.ai", ignoreCase = true)) {
            connection.setRequestProperty("HTTP-Referer", "https://github.com/LiteYears/EarthExplorer")
            connection.setRequestProperty("X-Title", "Earth Explorer")
        }
    }

    private fun extractText(raw: Any?): String = when (raw) {
        null, JSONObject.NULL -> ""
        is String -> raw
        is JSONArray -> buildString {
            for (i in 0 until raw.length()) {
                val part = raw.opt(i)
                when (part) {
                    is String -> append(part)
                    is JSONObject -> {
                        val text = part.optString("text")
                        if (text.isNotBlank() && text != "null") append(text)
                    }
                }
            }
        }
        else -> ""
    }

    private fun extractReasoningText(message: JSONObject?): String {
        if (message == null) return ""
        val candidates = listOf("reasoning_content", "reasoning", "thinking")
        for (key in candidates) {
            val text = extractText(message.opt(key))
            if (text.isNotBlank()) return text
        }
        return ""
    }

    private fun stripThinkingBlocks(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutClosed = THINK_BLOCK_REGEX.replace(raw, "")
        // Handle truncated unclosed <think> block gracefully
        val openIdx = withoutClosed.indexOf("<think>", ignoreCase = true)
        return if (openIdx >= 0) withoutClosed.substring(0, openIdx) else withoutClosed
    }

    private fun isOpenAiReasoningSeries(modelId: String): Boolean {
        val m = modelId.lowercase(Locale.US).substringAfterLast('/')
        return m.startsWith("o1") || m.startsWith("o3") || m.startsWith("o4") || m.startsWith("gpt-5")
    }

    fun resolveEndpoint(rawBaseUrl: String): String? {
        val trimmed = normalizeBaseUrl(rawBaseUrl) ?: return null
        val full = when {
            trimmed.endsWith("/chat/completions", ignoreCase = true) -> trimmed
            trimmed.endsWith("/v1", ignoreCase = true) ||
                trimmed.endsWith("/v2", ignoreCase = true) ||
                trimmed.endsWith("/openai", ignoreCase = true) ||
                trimmed.endsWith("/v1beta/openai", ignoreCase = true) -> "$trimmed/chat/completions"
            hasNoPath(trimmed) -> "$trimmed/v1/chat/completions"
            else -> "$trimmed/chat/completions"
        }
        return validateHttpsUrl(full)
    }

    fun resolveModelsEndpoint(rawBaseUrl: String): String? {
        val trimmed = normalizeBaseUrl(rawBaseUrl) ?: return null
        val base = when {
            trimmed.endsWith("/chat/completions", ignoreCase = true) ->
                trimmed.substringBeforeLast("/chat/completions")
            trimmed.endsWith("/models", ignoreCase = true) -> return validateHttpsUrl(trimmed)
            hasNoPath(trimmed) -> "$trimmed/v1"
            else -> trimmed
        }
        return validateHttpsUrl("$base/models")
    }

    private fun normalizeBaseUrl(rawBaseUrl: String): String? {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (trimmed.isBlank() || trimmed.length > 512) return null
        if (trimmed.contains('\\') || trimmed.any { it.isISOControl() }) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        return trimmed
    }

    private fun hasNoPath(url: String): Boolean = runCatching {
        val path = URL(url).path
        path.isNullOrBlank() || path == "/"
    }.getOrDefault(false)

    private fun validateHttpsUrl(full: String): String? = runCatching {
        val url = URL(full)
        if (!url.protocol.equals("https", ignoreCase = true)) return@runCatching null
        if (!url.userInfo.isNullOrEmpty()) return@runCatching null
        val host = url.host?.lowercase(Locale.US)?.trim().orEmpty()
        if (host.isBlank() || host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
            return@runCatching null
        }
        val port = url.port
        if (port != -1 && port != 443) return@runCatching null
        full
    }.getOrNull()

    private fun isPublicHost(endpoint: String): Boolean = runCatching {
        val host = URL(endpoint).host
        val addresses = InetAddress.getAllByName(host)
        if (addresses.isEmpty()) return@runCatching false
        addresses.none { addr -> isBlockedAddress(addr) }
    }.getOrDefault(false)

    private fun isBlockedAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress ||
            addr.isLoopbackAddress ||
            addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress ||
            addr.isMulticastAddress
        ) {
            return true
        }
        val bytes = addr.address
        if (bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            // Block 0.0.0.0/8, 100.64.0.0/10 (CGNAT), 192.0.0.0/24, 198.18.0.0/15
            if (b0 == 0) return true
            if (b0 == 100 && b1 in 64..127) return true
            if (b0 == 169 && b1 == 254) return true
            if (b0 == 192 && b1 == 0 && (bytes[2].toInt() and 0xFF) == 0) return true
            if (b0 == 198 && (b1 == 18 || b1 == 19)) return true
        } else if (bytes.size == 16) {
            // Block IPv6 Unique Local Addresses (fc00::/7)
            val b0 = bytes[0].toInt() and 0xFF
            if (b0 and 0xFE == 0xFC) return true
        }
        return false
    }

    private fun readStreamBounded(stream: InputStream?, maxBytes: Int): String {
        if (stream == null) return ""
        return InputStreamReader(stream, StandardCharsets.UTF_8).use { reader ->
            val sb = StringBuilder()
            val buf = CharArray(4096)
            var total = 0
            while (true) {
                val read = reader.read(buf)
                if (read == -1) break
                val allowed = maxBytes - total
                if (allowed <= 0) {
                    throw IllegalStateException("Response exceeded the maximum allowed size.")
                }
                val toAppend = minOf(read, allowed)
                sb.append(buf, 0, toAppend)
                total += toAppend
            }
            sb.toString()
        }
    }

    private fun formatHttpError(code: Int, body: String): String {
        val detail = runCatching {
            val obj = JSONObject(body)
            val errObj = obj.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() && it != "null" }
                ?: obj.optString("detail").takeIf { it.isNotBlank() && it != "null" }
                ?: obj.optString("message").takeIf { it.isNotBlank() && it != "null" }
        }.getOrNull()

        val hint = when (code) {
            400 -> "Bad request — check the model ID and request settings."
            401 -> "Unauthorized — check that your API key is valid and active."
            403 -> "Forbidden — your key may lack inference permission for this endpoint."
            404 -> "Endpoint or model not found — tap Fetch Models to pick an active model ID."
            410 -> "Model retired or unavailable — choose a newer model ID."
            429 -> "Rate limit reached — wait a moment and retry."
            in 500..504 -> "Provider server error or timeout ($code) — try again shortly."
            else -> "HTTP error $code."
        }
        return if (!detail.isNullOrBlank()) "$hint\n$detail" else hint
    }

    private fun messageJson(role: String, content: String): JSONObject =
        JSONObject()
            .put("role", role)
            .put("content", content)

    private fun buildSystemPrompt(language: String): String = """
        You are Earth Explorer AI, a knowledgeable geography, travel, and cultural guide inside an Android Street View exploration app.
        Respond in $language.
        You ONLY receive real text/geographic metadata extracted from the active MapCrunch / Google Street View page (no image pixels).
        STRICT ACCURACY RULES:
        - NEVER fabricate an exact photo capture date, exact time of day, weather, or camera details that are not present in the metadata.
        - If a metadata field says "Not provided", explicitly mention that it is unavailable from this view.
        - Organize your response cleanly with these Markdown headings:
          ## Where It Is
          ## Culture & Local Life
          ## Place & Surroundings
          ## Photo & View Metadata
        - Keep descriptions rich, vivid, factual, and concise (around 180–280 words). Use bullet points inside sections where helpful.
    """.trimIndent()

    private fun buildLocationPrompt(m: ViewMetadata): String {
        val countryNames = m.activeCountries
            .mapNotNull { CountryCatalog.findByCode(it)?.name }
            .joinToString(", ")
            .ifBlank { "Not specified" }

        val modes = buildList {
            if (m.isUrban) add("Urban")
            if (m.isIndoor) add("Indoor")
            if (m.isStealth) add("Stealth mode active")
        }.joinToString(", ").ifBlank { "Standard outdoor" }

        return buildString {
            appendLine("Explain this Street View location based on the extracted metadata below:")
            appendLine()
            appendLine("- Address: ${m.address.ifBlank { "Not provided" }}")
            appendLine("- Panorama location description: ${m.locationDescription.ifBlank { "Not provided" }}")
            appendLine("- Coordinates (lat, lng): ${m.formattedCoordinates ?: "Not provided"}")
            appendLine("- Picture capture date shown on page: ${m.captureDate.ifBlank { "Not provided" }}")
            appendLine("- Imagery copyright/source: ${m.copyright.ifBlank { "Not provided" }}")
            appendLine("- Time of day picture was taken: Not provided by Street View metadata")
            if (m.isViewOfTheDay) {
                appendLine("- Featured View of the Day: Yes (${m.viewOfTheDayDate.ifBlank { "date unavailable" }})")
                appendLine("- Discovered by: ${m.discoveredBy.ifBlank { "Not provided" }}")
            }
            if (m.heading != null || m.pitch != null) {
                val h = m.heading?.let { "%.1f°".format(Locale.US, it) } ?: "n/a"
                val p = m.pitch?.let { "%.1f°".format(Locale.US, it) } ?: "n/a"
                val z = m.zoom?.let { "%.1f".format(Locale.US, it) } ?: "n/a"
                appendLine("- Camera orientation: heading $h, pitch $p, zoom $z")
            }
            appendLine("- Panorama ID: ${m.panoId.ifBlank { "Not provided" }}")
            appendLine("- Selected country filter: $countryNames")
            appendLine("- Exploration mode: $modes")
            appendLine("- Permalink: ${m.effectiveUrl.ifBlank { "Not provided" }}")
        }
    }

    private data class RequestOptions(
        val maxTokens: Int,
        val useMaxCompletionTokens: Boolean,
        val includeTemperature: Boolean,
        val disableThinking: Boolean
    )

    private sealed interface CallOutcome {
        data class Success(val response: AiGuideResponse) : CallOutcome
        data object EmptyReasoningExhausted : CallOutcome
        data class HttpFailure(val code: Int, val rawBody: String) : CallOutcome
        data class GenericFailure(val message: String) : CallOutcome
    }

    private companion object {
        const val USER_AGENT = "EarthExplorerAndroid/1.0"
        const val CONNECT_TIMEOUT_MS = 15_000
        const val EXPLAIN_TIMEOUT_MS = 60_000
        const val TEST_TIMEOUT_MS = 25_000
        const val TEST_MAX_TOKENS = 256
        const val RETRY_TEST_MAX_TOKENS = 1024
        const val EXPLAIN_MAX_TOKENS = 2048
        const val FOLLOW_UP_MAX_TOKENS = 1536
        const val RETRY_EXPLAIN_MAX_TOKENS = 4096
        const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
        const val REASONING_VERIFIED_PREFIX = "[REASONING_OK]"
        val THINK_BLOCK_REGEX = Regex("<think>[\\s\\S]*?</think>", setOf(RegexOption.IGNORE_CASE))
    }
}
