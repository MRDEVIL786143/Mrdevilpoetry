package com.example.domain.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object ModerationUtils {
    const val MIN_URDU_LENGTH = 10
    const val MAX_URDU_LENGTH = 2400
    const val MAX_ROMAN_LENGTH = 2400
    const val MAX_NAME_LENGTH = 32
    const val MAX_POSTS_PER_DAY = 5
    const val AUTO_HIDE_REPORT_THRESHOLD = 3L

    private val blockedWords = setOf(
        "fuck", "fucking", "fucker", "shit", "bitch", "asshole", "bastard",
        "whore", "slut", "cunt", "dick", "pussy", "motherfucker", "nigger",
        "faggot", "rape", "porn", "nude", "xxx",
        "madarchod", "bhenchod", "bhosdike", "chutiya", "gandu", "harami",
        "randi", "kamina", "kutta", "kutti", "lauda", "lund", "chut", "gashti",
        "مادرچود", "بہن چود", "چوتیا", "حرامی", "رنڈی", "بھوسڑی", "کمینہ"
    )

    private val englishTokenRegex = Regex("""[a-zA-Z0-9]+""")

    fun containsProfanity(text: String): Boolean {
        if (text.isBlank()) return false
        val lower = text.lowercase(Locale.ROOT)
        // Check whole-word matches for Latin tokens
        val tokens = englishTokenRegex.findAll(lower).map { it.value }.toSet()
        for (bad in blockedWords) {
            if (bad.all { it.code < 128 }) {
                if (bad in tokens) return true
            } else {
                if (lower.contains(bad)) return true
            }
        }
        return false
    }

    sealed interface ValidationResult {
        data object Valid : ValidationResult
        data class Invalid(val message: String) : ValidationResult
    }

    fun validatePost(
        urdu: String,
        roman: String,
        displayName: String
    ): ValidationResult {
        val cleanName = displayName.trim()
        if (cleanName.length < 2) {
            return ValidationResult.Invalid("Display name must be at least 2 characters.")
        }
        if (cleanName.length > MAX_NAME_LENGTH) {
            return ValidationResult.Invalid("Display name cannot exceed $MAX_NAME_LENGTH characters.")
        }
        if (cleanName.equals("MR DEVIL", ignoreCase = true) ||
            cleanName.contains("mr devil", ignoreCase = true)
        ) {
            return ValidationResult.Invalid("Please choose your own pen name (MR DEVIL is reserved).")
        }
        if (containsProfanity(cleanName)) {
            return ValidationResult.Invalid("Display name violates community guidelines.")
        }

        val cleanUrdu = urdu.trim()
        if (cleanUrdu.length < MIN_URDU_LENGTH) {
            return ValidationResult.Invalid("Poem text must be at least $MIN_URDU_LENGTH characters.")
        }
        if (cleanUrdu.length > MAX_URDU_LENGTH) {
            return ValidationResult.Invalid("Poem text is too long (max $MAX_URDU_LENGTH characters).")
        }
        if (containsProfanity(cleanUrdu)) {
            return ValidationResult.Invalid("Your post contains language that violates Community Rules.")
        }

        val cleanRoman = roman.trim()
        if (cleanRoman.length > MAX_ROMAN_LENGTH) {
            return ValidationResult.Invalid("Roman Urdu text is too long (max $MAX_ROMAN_LENGTH characters).")
        }
        if (containsProfanity(cleanRoman)) {
            return ValidationResult.Invalid("Roman Urdu text contains language that violates Community Rules.")
        }

        return ValidationResult.Valid
    }

    fun todayUtcDate(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date())
    }
}
