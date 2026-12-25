package com.earthexplorer.app.data

import android.net.Uri
import com.earthexplorer.app.domain.model.LocationEntry

object MapCrunchUrlValidator {

    const val HOME_URL = "https://www.mapcrunch.com/"
    private const val CANONICAL_HOST = "www.mapcrunch.com"

    private val allowedWebViewHostSuffixes = listOf(
        "mapcrunch.com",
        "google.com",
        "googleapis.com",
        "gstatic.com",
        "ggpht.com",
        "googleusercontent.com"
    )

    private val blockedSchemes = setOf("javascript", "file", "content", "data", "about")

    fun normalizeUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        if (trimmed.length > 2048 || trimmed.contains('\\') || trimmed.any { it.isISOControl() }) {
            return null
        }
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        if (!parsed.userInfo.isNullOrEmpty()) return null
        val port = parsed.port
        if (port != -1 && port != 80 && port != 443) return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        val host = parsed.host?.lowercase() ?: return null
        if (!isMapCrunchHost(host)) return null

        // MapCrunch's getPermLink() emits http:// URLs; upgrade to https:// cleanly.
        val builder = parsed.buildUpon().scheme("https")
        if (host == "mapcrunch.com" || port != -1) {
            builder.authority(if (host == "mapcrunch.com") CANONICAL_HOST else host)
        }
        return builder.build().toString()
    }

    fun isValidSavedUrl(url: String?): Boolean = normalizeUrl(url) != null

    fun isMapCrunchHost(host: String?): Boolean {
        val h = host?.lowercase() ?: return false
        return h == "mapcrunch.com" || h.endsWith(".mapcrunch.com")
    }

    fun isAllowedInWebView(uri: Uri): Boolean {
        val raw = uri.toString()
        if (raw.contains('\\') || raw.any { it.isISOControl() }) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val port = uri.port
        if (port != -1 && port != 80 && port != 443) return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme in blockedSchemes) return false
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host?.lowercase() ?: return false
        return allowedWebViewHostSuffixes.any { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
    }

    fun isSafeExternalUri(uri: Uri): Boolean {
        val raw = uri.toString()
        if (raw.contains('\\') || raw.any { it.isISOControl() }) return false
        val scheme = uri.scheme?.lowercase() ?: return false
        return scheme == "https" || scheme == "http" || scheme == "mailto"
    }

    fun buildLocationEntry(
        url: String,
        address: String,
        activeCountries: Set<String>
    ): LocationEntry? {
        val normalized = normalizeUrl(url) ?: return null
        val cleanAddress = address.trim()
        val singleCountry = activeCountries.singleOrNull()
        val title = when {
            cleanAddress.isNotEmpty() -> cleanAddress
            normalized.contains("/p/") -> "Saved MapCrunch View"
            else -> "MapCrunch Exploration"
        }
        val id = normalized.hashCode().toUInt().toString(16) + "_" + System.currentTimeMillis()
        return LocationEntry(
            id = id,
            url = normalized,
            title = title,
            address = cleanAddress,
            countryCode = if (singleCountry != null) singleCountry else null,
            timestamp = System.currentTimeMillis()
        )
    }

    fun isPermalink(url: String): Boolean {
        val normalized = normalizeUrl(url) ?: return false
        return normalized.contains("/p/")
    }

    fun extractDisplayHost(url: String): String {
        return runCatching { Uri.parse(url).path?.takeIf { it.isNotBlank() && it != "/" } ?: "mapcrunch.com" }
            .getOrDefault("mapcrunch.com")
    }
}
