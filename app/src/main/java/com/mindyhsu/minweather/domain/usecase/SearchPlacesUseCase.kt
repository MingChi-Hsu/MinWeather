package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.repository.LocationRepository
import javax.inject.Inject

/**
 * Searches places by name, but only for text long enough to be a place name,
 * so very short text does not cost a request.
 */
class SearchPlacesUseCase @Inject constructor(
    private val locationRepository: LocationRepository
) {
    suspend operator fun invoke(query: String): Result<List<Place>> =
        if (canSearch(query)) {
            locationRepository.searchPlace(locationName = query, limit = RESULT_LIMIT)
        } else {
            Result.Success(emptyList())
        }

    /**
     * Many Chinese, Japanese and Korean place names are only two characters (e.g. 台北),
     * while two Latin letters are too short to mean anything.
     */
    fun canSearch(query: String): Boolean {
        val trimmed = query.trim()
        val hasCjk = trimmed.any { Character.UnicodeScript.of(it.code) in CJK_SCRIPTS }
        return trimmed.length >= if (hasCjk) 2 else 3
    }

    private companion object {
        const val RESULT_LIMIT = 5

        val CJK_SCRIPTS = setOf(
            Character.UnicodeScript.HAN,
            Character.UnicodeScript.HIRAGANA,
            Character.UnicodeScript.KATAKANA,
            Character.UnicodeScript.HANGUL
        )
    }
}
