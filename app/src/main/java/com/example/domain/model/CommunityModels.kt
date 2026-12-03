package com.example.domain.model

enum class CommunityFeedSort(val label: String) {
    NEWEST("Newest"),
    TRENDING("Trending")
}

enum class ReportReason(val label: String, val code: String) {
    SPAM("Spam or advertisement", "spam"),
    OFFENSIVE("Offensive or abusive language", "offensive"),
    HATE_OR_HARASSMENT("Hate speech or harassment", "harassment"),
    NOT_POETRY("Not poetry / gibberish", "not_poetry"),
    COPYRIGHT("Copied copyrighted work", "copyright")
}

data class CommunityPoem(
    val id: String,
    val uid: String,
    val authorName: String,
    val category: String,
    val type: String,
    val urdu: String,
    val roman: String,
    val likesCount: Long,
    val reportCount: Long,
    val createdAtMillis: Long,
    val dateAdded: String,
    val isLikedByMe: Boolean = false,
    val isReportedByMe: Boolean = false,
    val isOwnPost: Boolean = false
) {
    val displayAuthor: String
        get() = "by ${authorName.ifBlank { "Poet" }}"

    fun toSharePoem(): Poem = Poem(
        id = "comm_$id",
        category = category,
        type = type,
        urdu = urdu,
        roman = roman,
        author = displayAuthor,
        dateAdded = dateAdded,
        isFavorite = false,
        source = PoemSources.COMMUNITY
    )
}

data class CommunityUiState(
    val isConfigured: Boolean = false,
    val isLoading: Boolean = false,
    val isPosting: Boolean = false,
    val currentUid: String? = null,
    val displayName: String = "",
    val sort: CommunityFeedSort = CommunityFeedSort.NEWEST,
    val selectedCategory: String? = null,
    val poems: List<CommunityPoem> = emptyList(),
    val errorMessage: String? = null,
    val statusMessage: String? = null
)
