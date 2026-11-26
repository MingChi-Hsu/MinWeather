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
    fun displayName() = listOfNotNull(name, state, country).joinToString(", ")

    // TODO(fix/local-place-name): use the name in the app's language. Returns the default name for now,
    // so the failing tests compile
    fun localizedName(locale: Locale): String = name
}
