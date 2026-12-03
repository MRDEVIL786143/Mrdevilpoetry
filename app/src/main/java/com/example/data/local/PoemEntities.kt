package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.Poem
import com.example.domain.model.PoemSources
import com.example.domain.util.UrduNormalizer

@Entity(
    tableName = "poems",
    indices = [
        Index(value = ["category"]),
        Index(value = ["type"]),
        Index(value = ["source"]),
        Index(value = ["dateAdded"]),
        Index(value = ["isFavorite"]),
        Index(value = ["isHidden"]),
        Index(value = ["normalizedUrdu"])
    ]
)
data class PoemEntity(
    @PrimaryKey val id: String,
    val category: String,
    val type: String,
    val urdu: String,
    val roman: String,
    val author: String,
    val dateAdded: String,
    val isFavorite: Boolean = false,
    val isNew: Boolean = false,
    val isUserCreated: Boolean = false,
    val collectionName: String = "General",
    val viewCount: Int = 0,
    val lastReadAt: Long = 0L,
    val source: String = PoemSources.CLASSIC,
    val normalizedUrdu: String = UrduNormalizer.normalize(urdu),
    val isHidden: Boolean = false
) {
    fun toDomain(): Poem = Poem(
        id = id,
        category = category,
        type = type,
        urdu = urdu,
        roman = roman,
        author = author,
        dateAdded = dateAdded,
        isFavorite = isFavorite,
        isNew = isNew,
        isUserCreated = isUserCreated,
        collectionName = collectionName,
        viewCount = viewCount,
        lastReadAt = lastReadAt,
        source = source
    )
}

fun Poem.toEntity(): PoemEntity = PoemEntity(
    id = id,
    category = category,
    type = type,
    urdu = urdu,
    roman = roman,
    author = author,
    dateAdded = dateAdded,
    isFavorite = isFavorite,
    isNew = isNew,
    isUserCreated = isUserCreated,
    collectionName = collectionName,
    viewCount = viewCount,
    lastReadAt = lastReadAt,
    source = source,
    normalizedUrdu = UrduNormalizer.normalize(urdu),
    isHidden = false
)

@Entity(tableName = "collections")
data class FavoriteCollectionEntity(
    @PrimaryKey val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis()
)
