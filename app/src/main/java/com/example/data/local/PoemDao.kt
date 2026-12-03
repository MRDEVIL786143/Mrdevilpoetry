package com.example.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class CategoryCountRow(
    val category: String,
    val count: Int
)

data class PoemSyncMeta(
    val id: String,
    val urdu: String,
    val roman: String,
    val category: String,
    val type: String,
    val source: String,
    val isFavorite: Boolean,
    val collectionName: String,
    val viewCount: Int,
    val lastReadAt: Long,
    val isNew: Boolean,
    val isHidden: Boolean
)

@Dao
interface PoemDao {
    @Query("SELECT COUNT(*) FROM poems WHERE isHidden = 0")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT category, COUNT(*) AS count FROM poems WHERE isHidden = 0 GROUP BY category")
    fun observeCategoryCounts(): Flow<List<CategoryCountRow>>

    @Query("SELECT * FROM poems WHERE isHidden = 0 ORDER BY dateAdded DESC, id ASC LIMIT 200")
    fun observeAllPoemsPreview(): Flow<List<PoemEntity>>

    @Query(
        """
        SELECT * FROM poems
        WHERE isHidden = 0
          AND (:category IS NULL OR category = :category)
          AND (:type IS NULL OR type = :type)
          AND (
            (:includeClassic = 1 AND source = 'classic') OR
            (:includeGenerated = 1 AND source = 'generated') OR
            (:includeCommunity = 1 AND source = 'community')
          )
        ORDER BY dateAdded DESC, id DESC
        """
    )
    fun pagingExploreNewest(
        category: String?,
        type: String?,
        includeClassic: Boolean,
        includeGenerated: Boolean,
        includeCommunity: Boolean
    ): PagingSource<Int, PoemEntity>

    @Query(
        """
        SELECT * FROM poems
        WHERE isHidden = 0
          AND (:category IS NULL OR category = :category)
          AND (:type IS NULL OR type = :type)
          AND (
            (:includeClassic = 1 AND source = 'classic') OR
            (:includeGenerated = 1 AND source = 'generated') OR
            (:includeCommunity = 1 AND source = 'community')
          )
        ORDER BY viewCount DESC, isFavorite DESC, dateAdded DESC
        """
    )
    fun pagingExplorePopular(
        category: String?,
        type: String?,
        includeClassic: Boolean,
        includeGenerated: Boolean,
        includeCommunity: Boolean
    ): PagingSource<Int, PoemEntity>

    @Query("SELECT * FROM poems WHERE isHidden = 0 AND isFavorite = 1 ORDER BY lastReadAt DESC, dateAdded DESC")
    fun observeFavorites(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE isHidden = 0 AND isUserCreated = 1 ORDER BY dateAdded DESC, id DESC")
    fun observeUserCreated(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE isHidden = 0 ORDER BY viewCount DESC, dateAdded DESC LIMIT 12")
    fun observeTrending(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE isHidden = 0 ORDER BY dateAdded DESC, id DESC LIMIT 12")
    fun observeLatest(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE isHidden = 0 AND lastReadAt > 0 ORDER BY lastReadAt DESC LIMIT 10")
    fun observeContinueReading(): Flow<List<PoemEntity>>

    @Query(
        """
        SELECT * FROM poems
        WHERE isHidden = 0 AND (
            urdu LIKE '%' || :query || '%'
            OR roman LIKE '%' || :query || '%'
            OR category LIKE '%' || :query || '%'
            OR author LIKE '%' || :query || '%'
        )
        ORDER BY dateAdded DESC
        LIMIT 200
        """
    )
    fun searchPoems(query: String): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE id = :id LIMIT 1")
    suspend fun getPoemById(id: String): PoemEntity?

    @Query("SELECT * FROM poems WHERE isHidden = 0 ORDER BY dateAdded DESC, id ASC LIMIT :limit OFFSET :offset")
    suspend fun getPoemsPage(limit: Int, offset: Int): List<PoemEntity>

    @Query("SELECT * FROM poems WHERE isHidden = 0 AND id = :id LIMIT 1")
    fun observePoemById(id: String): Flow<PoemEntity?>

    @Query(
        """
        SELECT id, urdu, roman, category, type, source, isFavorite, collectionName, viewCount, lastReadAt, isNew, isHidden
        FROM poems
        """
    )
    suspend fun getAllSyncMeta(): List<PoemSyncMeta>

    @Query("SELECT normalizedUrdu FROM poems WHERE normalizedUrdu != ''")
    suspend fun getAllNormalizedUrdu(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM poems WHERE normalizedUrdu = :normalizedUrdu LIMIT 1)")
    suspend fun existsByNormalizedUrdu(normalizedUrdu: String): Boolean

    @Query("SELECT * FROM poems WHERE isHidden = 0 AND isFavorite = 1")
    suspend fun getFavoritesOnce(): List<PoemEntity>

    @Query("SELECT COUNT(*) FROM poems")
    suspend fun getPoemCount(): Int

    @Query("SELECT id FROM poems WHERE isHidden = 0 ORDER BY id ASC LIMIT 1 OFFSET :offset")
    suspend fun getPoemIdAtOffset(offset: Int): String?

    @Query("SELECT * FROM poems WHERE isHidden = 0 AND category = :category ORDER BY dateAdded DESC LIMIT :limit")
    suspend fun getNeighborsInCategory(category: String, limit: Int = 50): List<PoemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(poems: List<PoemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(poem: PoemEntity)

    @Query("DELETE FROM poems WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE poems SET isHidden = 1 WHERE id = :id")
    suspend fun hidePoem(id: String)

    @Query("UPDATE poems SET isFavorite = :isFavorite, collectionName = :collectionName WHERE id = :id")
    suspend fun updateFavorite(id: String, isFavorite: Boolean, collectionName: String)

    @Query("UPDATE poems SET viewCount = viewCount + 1, lastReadAt = :timestamp, isNew = 0 WHERE id = :id")
    suspend fun markAsRead(id: String, timestamp: Long)

    @Query("UPDATE poems SET isNew = 0 WHERE isNew = 1")
    suspend fun clearNewBadges()

    @Query("DELETE FROM poems WHERE isUserCreated = 0 AND isFavorite = 0")
    suspend fun deleteCachedNonFavoritePoems()

    // Collections
    @Query("SELECT * FROM collections ORDER BY createdAt ASC")
    fun observeCollections(): Flow<List<FavoriteCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCollection(collection: FavoriteCollectionEntity)

    @Query("DELETE FROM collections WHERE name = :name AND name != 'General'")
    suspend fun deleteCollection(name: String)

    @Query("UPDATE poems SET collectionName = 'General' WHERE collectionName = :deletedName")
    suspend fun resetCollectionToGeneral(deletedName: String)

    // Recent Searches
    @Query("SELECT * FROM recent_searches ORDER BY timestamp DESC LIMIT 12")
    fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentSearch(search: RecentSearchEntity)

    @Query("DELETE FROM recent_searches WHERE query = :query")
    suspend fun deleteRecentSearch(query: String)

    @Query("DELETE FROM recent_searches")
    suspend fun clearRecentSearches()
}
