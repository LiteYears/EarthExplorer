package com.earthexplorer.app.domain.model

data class LocationEntry(
    val id: String,
    val url: String,
    val title: String,
    val address: String = "",
    val countryCode: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)
