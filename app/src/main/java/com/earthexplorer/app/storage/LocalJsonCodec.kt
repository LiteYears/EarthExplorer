package com.earthexplorer.app.storage

import com.earthexplorer.app.data.MapCrunchUrlValidator
import com.earthexplorer.app.domain.model.LocationEntry
import org.json.JSONArray
import org.json.JSONObject

object LocalJsonCodec {

    private const val DEFAULT_MAX_ENTRIES = 500
    private const val MAX_ID_LENGTH = 128
    private const val MAX_TITLE_LENGTH = 240
    private const val MAX_ADDRESS_LENGTH = 360
    private val COUNTRY_CODE_REGEX = Regex("^[a-z]{2}$")

    fun encodeLocations(entries: List<LocationEntry>): String {
        val array = JSONArray()
        entries.take(DEFAULT_MAX_ENTRIES).forEach { entry ->
            val normalizedUrl = MapCrunchUrlValidator.normalizeUrl(entry.url) ?: return@forEach
            val safeCountry = entry.countryCode?.lowercase()?.takeIf { COUNTRY_CODE_REGEX.matches(it) } ?: ""
            val obj = JSONObject()
                .put("id", entry.id.take(MAX_ID_LENGTH))
                .put("url", normalizedUrl)
                .put("title", entry.title.take(MAX_TITLE_LENGTH))
                .put("address", entry.address.take(MAX_ADDRESS_LENGTH))
                .put("countryCode", safeCountry)
                .put("timestamp", entry.timestamp.coerceAtLeast(0L))
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeLocations(raw: String?, maxEntries: Int = DEFAULT_MAX_ENTRIES): List<LocationEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        val limit = maxEntries.coerceIn(1, DEFAULT_MAX_ENTRIES)
        return runCatching {
            val array = JSONArray(raw)
            val count = minOf(array.length(), limit)
            val seenUrls = HashSet<String>(count)
            buildList(count) {
                for (i in 0 until array.length()) {
                    if (size >= limit) break
                    val obj = array.optJSONObject(i) ?: continue
                    val normalizedUrl = MapCrunchUrlValidator.normalizeUrl(obj.optString("url"))
                        ?: continue
                    if (!seenUrls.add(normalizedUrl)) continue
                    val id = obj.optString("id")
                        .trim()
                        .take(MAX_ID_LENGTH)
                        .ifBlank { "${normalizedUrl.hashCode().toUInt().toString(16)}_$i" }
                    val address = obj.optString("address").trim().take(MAX_ADDRESS_LENGTH)
                    val title = obj.optString("title").trim().take(MAX_TITLE_LENGTH).ifBlank {
                        address.ifBlank { "MapCrunch Exploration" }
                    }
                    val countryCode = obj.optString("countryCode")
                        .trim()
                        .lowercase()
                        .takeIf { COUNTRY_CODE_REGEX.matches(it) }
                    val now = System.currentTimeMillis()
                    val rawTs = obj.optLong("timestamp", 0L)
                    val timestamp = rawTs.coerceIn(0L, now + 86_400_000L)
                    add(
                        LocationEntry(
                            id = id,
                            url = normalizedUrl,
                            title = title,
                            address = address,
                            countryCode = countryCode,
                            timestamp = timestamp
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
