package com.kbseyam.prayertimes.feature.citysearch.domain.usecase

import javax.inject.Inject

class NormalizeCitySearchQueryUseCase @Inject constructor() {

    operator fun invoke(rawQuery: String): String {
        if (rawQuery.isBlank()) return ""

        val arabicNormalized = rawQuery
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')

        val sanitized = buildString(arabicNormalized.length) {
            for (ch in arabicNormalized) {
                if (ch in SPECIAL_FTS_CHARS) {
                    append(' ')
                } else {
                    append(ch)
                }
            }
        }

        val tokens = sanitized
            .trim()
            .split(WHITESPACE_REGEX)
            .filter { it.isNotBlank() }

        if (tokens.isEmpty()) return ""

        return tokens.joinToString(separator = " ") { token -> "$token*" }
    }

    companion object {
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val SPECIAL_FTS_CHARS = setOf('"', '*', '(', ')', ':', '-', '+', '^', '{', '}', '/', '\\')
    }
}
