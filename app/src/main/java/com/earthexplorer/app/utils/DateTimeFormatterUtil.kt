package com.earthexplorer.app.utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateTimeFormatterUtil {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

    fun formatRelative(timestampMillis: Long): String {
        val now = System.currentTimeMillis()
        val diff = (now - timestampMillis).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)

        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            else -> {
                val zone = ZoneId.systemDefault()
                val dateTime = Instant.ofEpochMilli(timestampMillis).atZone(zone)
                val localDate = dateTime.toLocalDate()
                val today = LocalDate.now(zone)
                when {
                    localDate == today.minusDays(1) -> "Yesterday, ${dateTime.format(timeFormatter)}"
                    localDate.year == today.year -> "${dateTime.format(shortDateFormatter)}, ${dateTime.format(timeFormatter)}"
                    else -> dateTime.format(dateFormatter)
                }
            }
        }
    }

    fun formatSectionLabel(timestampMillis: Long): String {
        val zone = ZoneId.systemDefault()
        val localDate = Instant.ofEpochMilli(timestampMillis).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
        return when {
            localDate == today -> "Today"
            localDate == today.minusDays(1) -> "Yesterday"
            localDate.isAfter(today.minusDays(7)) -> "This week"
            else -> localDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        }
    }
}
