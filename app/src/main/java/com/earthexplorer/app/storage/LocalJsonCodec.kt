package com.earthexplorer.app.storage

import com.earthexplorer.app.data.MapCrunchUrlValidator
import com.earthexplorer.app.domain.model.LocationEntry
import org.json.JSONArray
import org.json.JSONObject

object LocalJsonCodec {

    fun encodeLocations(entries: List<LocationEntry>): String {
        val array = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject()
                .put("id", entry.id)
                .put("url", entry.url)
                .put("title", entry.title)
                .put("address", entry.address)
                .put("countryCode", entry.countryCode ?: "")
                .put("timestamp", entry.timestamp)
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeLocations(raw: String?): List<LocationEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val normalizedUrl = MapCrunchUrlValidator.normalizeUrl(obj.optString("url"))
                        ?: continue
                    val id = obj.optString("id").ifBlank { "${normalizedUrl.hashCode()}_$i" }
                    val address = obj.optString("address")
                    val title = obj.optString("title").ifBlank {
                        address.ifBlank { "MapCrunch Exploration" }
                    }
                    val countryCode = obj.optString("countryCode").takeIf { it.isNotBlank() }
                    val timestamp = obj.optLong("timestamp", 0L)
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
