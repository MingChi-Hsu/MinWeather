package com.mindyhsu.minweather.domain.model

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
}
