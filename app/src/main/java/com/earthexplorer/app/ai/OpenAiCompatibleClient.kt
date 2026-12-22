package com.earthexplorer.app.ai

import com.earthexplorer.app.data.CountryCatalog
import com.earthexplorer.app.domain.model.AiChatMessage
import com.earthexplorer.app.domain.model.AiConfig
import com.earthexplorer.app.domain.model.AiGuideResponse
import com.earthexplorer.app.domain.model.AiTestResult
import com.earthexplorer.app.domain.model.ViewMetadata
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight zero-dependency OpenAI-compatible Chat Completions client
 * supporting NVIDIA NIM, OpenAI, OpenRouter, Groq, and custom HTTPS endpoints.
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

        executeChatCompletion(
            config = config,
            messages = messages,
            maxTokens = 900,
            temperature = 0.55,
            timeoutMs = EXPLAIN_TIMEOUT_MS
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

        executeChatCompletion(
            config = config,
            messages = messages,
            maxTokens = 650,
            temperature = 0.6,
            timeoutMs = EXPLAIN_TIMEOUT_MS
        )
    }

    suspend fun testConnection(config: AiConfig): AiTestResult = withContext(Dispatchers.IO) {
        val messages = JSONArray()
            .put(messageJson("user", "Reply with only: OK"))
        val result = executeChatCompletion(
            config = config,
            messages = messages,
            maxTokens = 16,
            temperature = 0.0,
            timeoutMs = TEST_TIMEOUT_MS
        )
        result.fold(
            onSuccess = { response ->
                AiTestResult(
                    success = true,
                    message = "Connected to ${response.modelUsed} in ${response.latencyMs} ms",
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

    private fun executeChatCompletion(
        config: AiConfig,
        messages: JSONArray,
        maxTokens: Int,
        temperature: Double,
        timeoutMs: Int
    ): Result<AiGuideResponse> {
        val endpoint = resolveEndpoint(config.baseUrl)
            ?: return Result.failure(
                IllegalArgumentException("Enter a valid HTTPS API base URL (for example https://integrate.api.nvidia.com/v1).")
            )

        if (config.apiKey.isBlank()) {
            return Result.failure(IllegalArgumentException("Add your API key in Settings first."))
        }
        if (config.model.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a model ID in Settings (for example meta/llama-3.3-70b-instruct)."))
        }

        val startedAt = System.currentTimeMillis()
        var connection: HttpURLConnection? = null
        return try {
            val payload = JSONObject()
                .put("model", config.model.trim())
                .put("messages", messages)
                .put("temperature", temperature)
                .put("max_tokens", maxTokens)
                .put("stream", false)

            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
                setRequestProperty("User-Agent", "EarthExplorerAndroid/1.0")
            }

            OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.let { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).use { it.readText() }
            }.orEmpty()

            if (code !in 200..299) {
                return Result.failure(IllegalStateException(formatHttpError(code, body)))
            }

            val json = JSONObject(body)
            val choices = json.optJSONArray("choices")
            val firstChoice = choices?.optJSONObject(0)
            val content = extractContent(firstChoice?.optJSONObject("message"))
            if (content.isBlank()) {
                return Result.failure(
                    IllegalStateException("The API returned an empty response. Try another model or retry.")
                )
            }

            val returnedModel = json.optString("model").ifBlank { config.model.trim() }
            val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

            Result.success(
                AiGuideResponse(
                    content = content.trim(),
                    modelUsed = returnedModel,
                    latencyMs = latency
                )
            )
        } catch (_: SocketTimeoutException) {
            Result.failure(
                IllegalStateException("Request timed out. The API model may be cold-starting or under load — retry or pick a faster model.")
            )
        } catch (_: UnknownHostException) {
            Result.failure(
                IllegalStateException("Could not resolve API host. Check your internet connection and base URL.")
            )
        } catch (t: Throwable) {
            Result.failure(
                IllegalStateException(t.message?.takeIf { it.isNotBlank() } ?: "Unexpected network error.")
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractContent(message: JSONObject?): String {
        if (message == null) return ""
        val raw = message.opt("content")
        return when (raw) {
            is String -> raw
            is JSONArray -> buildString {
                for (i in 0 until raw.length()) {
                    val part = raw.optJSONObject(i) ?: continue
                    val text = part.optString("text")
                    if (text.isNotBlank()) append(text)
                }
            }
            else -> ""
        }
    }

    private fun resolveEndpoint(rawBaseUrl: String): String? {
        val trimmed = rawBaseUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        val full = when {
            trimmed.endsWith("/chat/completions", ignoreCase = true) -> trimmed
            trimmed.endsWith("/v1", ignoreCase = true) -> "$trimmed/chat/completions"
            trimmed.endsWith("/openai", ignoreCase = true) -> "$trimmed/v1/chat/completions"
            else -> "$trimmed/chat/completions"
        }
        return runCatching {
            val url = URL(full)
            if (url.protocol.equals("https", ignoreCase = true) && !url.host.isNullOrBlank()) full else null
        }.getOrNull()
    }

    private fun formatHttpError(code: Int, body: String): String {
        val detail = runCatching {
            val obj = JSONObject(body)
            val errObj = obj.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("detail").takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()

        val hint = when (code) {
            400 -> "Bad request — check the model ID and request settings."
            401 -> "Unauthorized — check that your API key is valid and active."
            403 -> "Forbidden — your key may lack inference permission for this endpoint."
            404 -> "Endpoint or model not found — verify the base URL and model ID."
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
                val h = m.heading?.let { "%.1f°".format(java.util.Locale.US, it) } ?: "n/a"
                val p = m.pitch?.let { "%.1f°".format(java.util.Locale.US, it) } ?: "n/a"
                val z = m.zoom?.let { "%.1f".format(java.util.Locale.US, it) } ?: "n/a"
                appendLine("- Camera orientation: heading $h, pitch $p, zoom $z")
            }
            appendLine("- Panorama ID: ${m.panoId.ifBlank { "Not provided" }}")
            appendLine("- Selected country filter: $countryNames")
            appendLine("- Exploration mode: $modes")
            appendLine("- Permalink: ${m.effectiveUrl.ifBlank { "Not provided" }}")
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 15_000
        const val EXPLAIN_TIMEOUT_MS = 45_000
        const val TEST_TIMEOUT_MS = 20_000
    }
}
