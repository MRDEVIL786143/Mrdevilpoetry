package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PoemDao {
    @Query("SELECT * FROM poems ORDER BY dateAdded DESC, id ASC")
    fun observeAllPoems(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE isFavorite = 1 ORDER BY lastReadAt DESC, dateAdded DESC")
    fun observeFavorites(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE isUserCreated = 1 ORDER BY dateAdded DESC, id DESC")
    fun observeUserCreated(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems ORDER BY viewCount DESC, dateAdded DESC LIMIT 12")
    fun observeTrending(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems ORDER BY dateAdded DESC, id DESC LIMIT 12")
    fun observeLatest(): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE lastReadAt > 0 ORDER BY lastReadAt DESC LIMIT 10")
    fun observeContinueReading(): Flow<List<PoemEntity>>

    @Query(
        """
        SELECT * FROM poems
        WHERE urdu LIKE '%' || :query || '%'
           OR roman LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
           OR author LIKE '%' || :query || '%'
        ORDER BY dateAdded DESC
        """
    )
    fun searchPoems(query: String): Flow<List<PoemEntity>>

    @Query("SELECT * FROM poems WHERE id = :id LIMIT 1")
    suspend fun getPoemById(id: String): PoemEntity?

    @Query("SELECT * FROM poems")
    suspend fun getAllPoemsOnce(): List<PoemEntity>

    @Query("SELECT COUNT(*) FROM poems")
    suspend fun getPoemCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(poems: List<PoemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(poem: PoemEntity)

    @Query("DELETE FROM poems WHERE id = :id")
    suspend fun deleteById(id: String)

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
