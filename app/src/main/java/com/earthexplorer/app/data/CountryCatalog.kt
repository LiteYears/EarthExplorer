package com.earthexplorer.app.data

import com.earthexplorer.app.domain.model.CountryItem

/**
 * Countries verified directly from MapCrunch's live #countrylist markup
 * (data-code, title, and data-continent attributes).
 */
object CountryCatalog {

    val countries: List<CountryItem> = listOf(
        CountryItem("al", "Albania", 3),
        CountryItem("ad", "Andorra", 2),
        CountryItem("aq", "Antarctica", 7),
        CountryItem("ar", "Argentina", 6),
        CountryItem("au", "Australia", 4),
        CountryItem("bd", "Bangladesh", 3),
        CountryItem("be", "Belgium", 2),
        CountryItem("bm", "Bermuda", 7),
        CountryItem("bt", "Bhutan", 3),
        CountryItem("bo", "Bolivia", 6),
        CountryItem("bw", "Botswana", 5),
        CountryItem("br", "Brazil", 6),
        CountryItem("bg", "Bulgaria", 2),
        CountryItem("kh", "Cambodia", 3),
        CountryItem("ca", "Canada", 1),
        CountryItem("cl", "Chile", 6),
        CountryItem("co", "Colombia", 6),
        CountryItem("hr", "Croatia", 2),
        CountryItem("cz", "Czech Republic", 2),
        CountryItem("dk", "Denmark", 2),
        CountryItem("ec", "Ecuador", 6),
        CountryItem("ee", "Estonia", 2),
        CountryItem("fi", "Finland", 2),
        CountryItem("fr", "France", 2),
        CountryItem("de", "Germany", 2),
        CountryItem("gh", "Ghana", 5),
        CountryItem("gr", "Greece", 2),
        CountryItem("gl", "Greenland", 7),
        CountryItem("gt", "Guatemala", 1),
        CountryItem("nl", "Holland", 2),
        CountryItem("hk", "Hong Kong", 3),
        CountryItem("hu", "Hungary", 2),
        CountryItem("is", "Iceland", 2),
        CountryItem("id", "Indonesia", 3),
        CountryItem("ie", "Ireland", 2),
        CountryItem("ix", "Islands", 7),
        CountryItem("il", "Israel", 2),
        CountryItem("it", "Italy", 2),
        CountryItem("jp", "Japan", 3),
        CountryItem("kg", "Kyrgyzstan", 3),
        CountryItem("la", "Laos", 3),
        CountryItem("lv", "Latvia", 2),
        CountryItem("ls", "Lesotho", 5),
        CountryItem("lt", "Lithuania", 2),
        CountryItem("lu", "Luxembourg", 2),
        CountryItem("mo", "Macau", 3),
        CountryItem("mk", "Macedonia", 2),
        CountryItem("mg", "Madagascar", 5),
        CountryItem("my", "Malaysia", 3),
        CountryItem("mt", "Malta", 2),
        CountryItem("mx", "Mexico", 1),
        CountryItem("mn", "Mongolia", 3),
        CountryItem("me", "Montenegro", 3),
        CountryItem("nz", "New Zealand", 4),
        CountryItem("no", "Norway", 2),
        CountryItem("pe", "Peru", 6),
        CountryItem("ph", "Philippines", 3),
        CountryItem("pl", "Poland", 2),
        CountryItem("pt", "Portugal", 2),
        CountryItem("ro", "Romania", 2),
        CountryItem("ru", "Russia", 3),
        CountryItem("sn", "Senegal", 5),
        CountryItem("rs", "Serbia", 2),
        CountryItem("sg", "Singapore", 3),
        CountryItem("sk", "Slovakia", 2),
        CountryItem("si", "Slovenia", 2),
        CountryItem("za", "South Africa", 5),
        CountryItem("kr", "South Korea", 3),
        CountryItem("es", "Spain", 2),
        CountryItem("lk", "Sri Lanka", 3),
        CountryItem("sz", "Swaziland", 5),
        CountryItem("se", "Sweden", 2),
        CountryItem("ch", "Switzerland", 2),
        CountryItem("tw", "Taiwan", 3),
        CountryItem("th", "Thailand", 3),
        CountryItem("tn", "Tunisia", 5),
        CountryItem("tr", "Turkey", 2),
        CountryItem("ua", "Ukraine", 2),
        CountryItem("ae", "UAE", 3),
        CountryItem("ug", "Uganda", 5),
        CountryItem("gb", "UK", 2),
        CountryItem("us", "USA", 1),
        CountryItem("uy", "Uruguay", 6)
    ).sortedBy { it.name }

    private val byCode: Map<String, CountryItem> = countries.associateBy { it.code }

    fun findByCode(code: String?): CountryItem? = code?.lowercase()?.let(byCode::get)

    fun flagEmoji(code: String?): String {
        if (code == null || code.length != 2 || code == "ix") return "🌍"
        val upper = code.uppercase()
        val first = Character.codePointAt(upper, 0) - 'A'.code + 0x1F1E6
        val second = Character.codePointAt(upper, 1) - 'A'.code + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }
}
