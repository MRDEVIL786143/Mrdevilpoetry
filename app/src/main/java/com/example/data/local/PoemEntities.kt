package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.Poem

@Entity(tableName = "poems")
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
    val lastReadAt: Long = 0L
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
        lastReadAt = lastReadAt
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
    lastReadAt = lastReadAt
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
