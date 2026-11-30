package com.mindyhsu.minweather.domain.model

import java.util.Locale

/**
 * A place found by search.
 *
 * @property localNames the place's name in other languages, keyed by language code (e.g. "zh")
 */
data class Place(
    val name: String,
    val localNames: Map<String, String> = emptyMap(),
    val state: String? = null,
    val country: String? = null,
    val coordinates: Coordinates
) {
    fun displayName(locale: Locale) =
        listOfNotNull(localizedName(locale), state, country).joinToString(", ")

    // The name in the device language, like dates and times; there is no Chinese
    // name for Simplified or Traditional, so both use "zh"
    fun localizedName(locale: Locale): String {
        // toLanguageTag() gives current codes (e.g. "he"), while language can give old ones (e.g. "iw")
        val language = locale.toLanguageTag().substringBefore("-")
        return localNames[language]?.takeIf { it.isNotBlank() } ?: name
    }
}
