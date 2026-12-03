package com.example.domain.util

object UrduNormalizer {
    private val diacriticsRegex = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val nonWordRegex = Regex("[^\\w\\u0600-\\u06FF\\s]")
    private val whitespaceRegex = Regex("\\s+")

    fun normalize(urdu: String): String {
        if (urdu.isBlank()) return ""
        val stripped = diacriticsRegex.replace(urdu, "")
            .replace('ك', 'ک')
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ہ')
        return whitespaceRegex.replace(nonWordRegex.replace(stripped, " "), " ")
            .trim()
            .lowercase()
    }
}
