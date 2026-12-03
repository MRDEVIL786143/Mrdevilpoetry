package com.example.domain.model

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    AMOLED("AMOLED"),
    LIGHT("Light")
}

enum class ReadingTheme(
    val label: String,
    val bgHex: Long,
    val cardHex: Long,
    val urduTextHex: Long,
    val romanTextHex: Long,
    val accentHex: Long,
    val borderHex: Long
) {
    BLACK(
        label = "Obsidian",
        bgHex = 0xFF070709,
        cardHex = 0xFF101015,
        urduTextHex = 0xFFF5EFE6,
        romanTextHex = 0xFFB8B0A4,
        accentHex = 0xFFD4AF37,
        borderHex = 0xFF2B261C
    ),
    CHARCOAL(
        label = "Charcoal",
        bgHex = 0xFF141418,
        cardHex = 0xFF1D1D24,
        urduTextHex = 0xFFF2ECE2,
        romanTextHex = 0xFFAEA89F,
        accentHex = 0xFFD4AF37,
        borderHex = 0xFF34313A
    ),
    PAPER(
        label = "Paper",
        bgHex = 0xFFF6F2EA,
        cardHex = 0xFFFFFCF7,
        urduTextHex = 0xFF1A1816,
        romanTextHex = 0xFF5A534A,
        accentHex = 0xFF9B1B30,
        borderHex = 0xFFDFD6C7
    ),
    SEPIA(
        label = "Sepia",
        bgHex = 0xFFEFE4D0,
        cardHex = 0xFFF7EEDB,
        urduTextHex = 0xFF2C1E12,
        romanTextHex = 0xFF6B5542,
        accentHex = 0xFF8B5E1A,
        borderHex = 0xFFD4C1A3
    ),
    MIDNIGHT_BLUE(
        label = "Midnight",
        bgHex = 0xFF0A101D,
        cardHex = 0xFF111A2E,
        urduTextHex = 0xFFEDF2F7,
        romanTextHex = 0xFF9FB0C7,
        accentHex = 0xFFE2BE6B,
        borderHex = 0xFF24334E
    ),
    CRIMSON(
        label = "Crimson",
        bgHex = 0xFF1E090E,
        cardHex = 0xFF2C0F16,
        urduTextHex = 0xFFF9ECEF,
        romanTextHex = 0xFFD6B5BD,
        accentHex = 0xFFE5C16C,
        borderHex = 0xFF5A212E
    )
}

enum class CardTemplate(
    val label: String,
    val startColor: Long,
    val endColor: Long,
    val frameColor: Long,
    val urduColor: Long,
    val romanColor: Long,
    val signatureColor: Long
) {
    OBSIDIAN_GOLD(
        label = "Obsidian Gold",
        startColor = 0xFF070709,
        endColor = 0xFF17141B,
        frameColor = 0xFFD4AF37,
        urduColor = 0xFFF7F1E5,
        romanColor = 0xFFB8B0A0,
        signatureColor = 0xFFD4AF37
    ),
    CRIMSON_VELVET(
        label = "Crimson Velvet",
        startColor = 0xFF18060A,
        endColor = 0xFF3A0E19,
        frameColor = 0xFFE5C16C,
        urduColor = 0xFFFDF2F4,
        romanColor = 0xFFD7B6BE,
        signatureColor = 0xFFE5C16C
    ),
    MIDNIGHT_INK(
        label = "Midnight Ink",
        startColor = 0xFF070D19,
        endColor = 0xFF132038,
        frameColor = 0xFFD9B86C,
        urduColor = 0xFFF0F4FA,
        romanColor = 0xFFA6B6CC,
        signatureColor = 0xFFD9B86C
    ),
    ROYAL_CHARCOAL(
        label = "Royal Charcoal",
        startColor = 0xFF121216,
        endColor = 0xFF24232B,
        frameColor = 0xFFC9A24D,
        urduColor = 0xFFF5EFE6,
        romanColor = 0xFFB0A99F,
        signatureColor = 0xFFC9A24D
    ),
    IVORY_NOIR(
        label = "Ivory Noir",
        startColor = 0xFFF7F2E8,
        endColor = 0xFFEAE0CE,
        frameColor = 0xFF9C7A32,
        urduColor = 0xFF181614,
        romanColor = 0xFF5A5246,
        signatureColor = 0xFF9B1B30
    ),
    ANTIQUE_SEPIA(
        label = "Antique Sepia",
        startColor = 0xFFE8D8BE,
        endColor = 0xFFD7C09E,
        frameColor = 0xFF6B4E1B,
        urduColor = 0xFF23170E,
        romanColor = 0xFF5D4632,
        signatureColor = 0xFF7B1929
    )
}

object PoemCategories {
    val all = listOf(
        "Sad",
        "Dard/Udasi",
        "Bewafai",
        "Mohabbat/Romantic",
        "Dosti",
        "Funny/Mazahiya",
        "Zindagi",
        "Motivational",
        "Dua/Islamic",
        "Maa-Baap",
        "Judai",
        "Intezar",
        "Attitude",
        "Eid/Special"
    )
}

object PoemTypes {
    val all = listOf(
        "2-line sher",
        "4-line",
        "ghazal",
        "nazm"
    )
}

object PoemSources {
    const val CLASSIC = "classic"
    const val GENERATED = "generated"
    const val COMMUNITY = "community"
}

data class Poem(
    val id: String,
    val category: String,
    val type: String,
    val urdu: String,
    val roman: String,
    val author: String,
    val dateAdded: String,
    val isFavorite: Boolean,
    val isNew: Boolean = false,
    val isUserCreated: Boolean = false,
    val collectionName: String = "General",
    val viewCount: Int = 0,
    val lastReadAt: Long = 0L,
    val source: String = PoemSources.CLASSIC
)

enum class SortOrder(val label: String) {
    NEWEST("Newest"),
    POPULAR("Popular")
}

sealed interface SyncState {
    data object Idle : SyncState
    data class Syncing(
        val processedCount: Int = 0,
        val estimatedTotal: Int = 0,
        val statusText: String = "Connecting..."
    ) : SyncState
    data class Success(val addedCount: Int, val updatedCount: Int) : SyncState
    data class Error(val message: String) : SyncState
}

enum class GeminiErrorType {
    MISSING_KEY,
    NO_INTERNET,
    INVALID_KEY,
    RATE_LIMIT,
    PARSE_ERROR,
    UNKNOWN
}

data class GeneratedSher(
    val urdu: String,
    val roman: String,
    val category: String,
    val type: String = "2-line sher"
)

sealed interface GeminiResult {
    data class Success(val shers: List<GeneratedSher>) : GeminiResult
    data class Error(val type: GeminiErrorType, val message: String) : GeminiResult
}

data class FillLibraryProgress(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val completedCount: Int = 0,
    val targetCount: Int = 0,
    val addedCount: Int = 0,
    val skippedDuplicates: Int = 0,
    val currentCategory: String = "",
    val statusMessage: String = "",
    val errorMessage: String? = null
)
