package com.example.data.remote

import com.example.data.local.PoemEntity
import kotlinx.serialization.Serializable

@Serializable
data class PoemDto(
    val id: String,
    val category: String,
    val type: String = "2-line sher",
    val urdu: String,
    val roman: String = "",
    val author: String = "MR DEVIL",
    val dateAdded: String = "",
    val isFavorite: Boolean = false
) {
    fun toEntity(
        preserveFavorite: Boolean = isFavorite,
        preserveCollection: String = "General",
        preserveViewCount: Int = 0,
        preserveLastReadAt: Long = 0L,
        markAsNew: Boolean = false
    ): PoemEntity = PoemEntity(
        id = id.trim(),
        category = category.trim().ifEmpty { "Zindagi" },
        type = type.trim().ifEmpty { "2-line sher" },
        urdu = urdu.trim(),
        roman = roman.trim(),
        author = author.trim().ifEmpty { "MR DEVIL" },
        dateAdded = dateAdded.trim().ifEmpty { "2026-12-01" },
        isFavorite = preserveFavorite,
        isNew = markAsNew,
        isUserCreated = false,
        collectionName = preserveCollection,
        viewCount = preserveViewCount,
        lastReadAt = preserveLastReadAt
    )
}
