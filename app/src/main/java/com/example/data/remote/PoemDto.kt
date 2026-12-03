package com.example.data.remote

import com.example.data.local.PoemEntity
import com.example.domain.model.PoemSources
import com.example.domain.util.UrduNormalizer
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
    val isFavorite: Boolean = false,
    val source: String = PoemSources.CLASSIC
) {
    fun toEntity(
        preserveFavorite: Boolean = isFavorite,
        preserveCollection: String = "General",
        preserveViewCount: Int = 0,
        preserveLastReadAt: Long = 0L,
        markAsNew: Boolean = false,
        preserveHidden: Boolean = false
    ): PoemEntity {
        val cleanUrdu = urdu.trim()
        return PoemEntity(
            id = id.trim(),
            category = category.trim().ifEmpty { "Zindagi" },
            type = type.trim().ifEmpty { "2-line sher" },
            urdu = cleanUrdu,
            roman = roman.trim(),
            author = author.trim().ifEmpty { "MR DEVIL" },
            dateAdded = dateAdded.trim().ifEmpty { "2026-12-01" },
            isFavorite = preserveFavorite,
            isNew = markAsNew,
            isUserCreated = false,
            collectionName = preserveCollection,
            viewCount = preserveViewCount,
            lastReadAt = preserveLastReadAt,
            source = source.trim().ifEmpty { PoemSources.CLASSIC },
            normalizedUrdu = UrduNormalizer.normalize(cleanUrdu),
            isHidden = preserveHidden
        )
    }
}
