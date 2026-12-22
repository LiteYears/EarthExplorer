package com.earthexplorer.app.domain.model

data class CountryItem(
    val code: String,
    val name: String,
    val continentId: Int
)

enum class ContinentGroup(val id: Int, val label: String) {
    ALL(0, "All"),
    NORTH_AMERICA(1, "N. America"),
    EUROPE(2, "Europe"),
    ASIA(3, "Asia"),
    OCEANIA(4, "Oceania"),
    AFRICA(5, "Africa"),
    SOUTH_AMERICA(6, "S. America"),
    OTHER(7, "Islands & Polar");

    companion object {
        fun fromId(id: Int): ContinentGroup =
            entries.firstOrNull { it.id == id } ?: OTHER
    }
}
