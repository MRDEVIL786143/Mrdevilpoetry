package com.example.data.repository

import android.content.Context
import com.example.data.local.FavoriteCollectionEntity
import com.example.data.local.PoemDao
import com.example.data.local.PoemEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.RecentSearchEntity
import com.example.data.remote.PoemDto
import com.example.data.remote.PoetrySyncService
import com.example.domain.model.Poem
import com.example.domain.model.SyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class PoetryRepository(
    private val context: Context,
    private val poemDao: PoemDao,
    private val preferencesManager: PreferencesManager,
    private val syncService: PoetrySyncService
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    val allPoems: Flow<List<Poem>> = poemDao.observeAllPoems().map { list ->
        list.map { it.toDomain() }
    }

    val favorites: Flow<List<Poem>> = poemDao.observeFavorites().map { list ->
        list.map { it.toDomain() }
    }

    val userCreatedPoems: Flow<List<Poem>> = poemDao.observeUserCreated().map { list ->
        list.map { it.toDomain() }
    }

    val trendingPoems: Flow<List<Poem>> = poemDao.observeTrending().map { list ->
        list.map { it.toDomain() }
    }

    val latestPoems: Flow<List<Poem>> = poemDao.observeLatest().map { list ->
        list.map { it.toDomain() }
    }

    val continueReadingPoems: Flow<List<Poem>> = poemDao.observeContinueReading().map { list ->
        list.map { it.toDomain() }
    }

    val collections: Flow<List<String>> = poemDao.observeCollections().map { list ->
        val names = list.map { it.name }
        if (names.contains("General")) names else listOf("General") + names
    }

    val recentSearches: Flow<List<String>> = poemDao.observeRecentSearches().map { list ->
        list.map { it.query }
    }

    fun searchPoems(query: String): Flow<List<Poem>> {
        return poemDao.searchPoems(query.trim()).map { list -> list.map { it.toDomain() } }
    }

    suspend fun getPoemById(id: String): Poem? = withContext(Dispatchers.IO) {
        poemDao.getPoemById(id)?.toDomain()
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        poemDao.insertCollection(FavoriteCollectionEntity(name = "General", createdAt = 0L))
        val count = poemDao.getPoemCount()
        if (count == 0) {
            seedFromAssets()
        }
    }

    private suspend fun seedFromAssets() {
        val rawJson = context.assets.open("poetry.json").bufferedReader().use { it.readText() }
        val dtos = json.decodeFromString<List<PoemDto>>(rawJson)
        val entities = dtos
            .filter { it.id.isNotBlank() && it.urdu.isNotBlank() }
            .map { dto -> dto.toEntity(markAsNew = false) }
        if (entities.isNotEmpty()) {
            poemDao.insertAll(entities)
            preferencesManager.setSeeded(true)
        }
    }

    suspend fun syncFromRemote(): SyncState = withContext(Dispatchers.IO) {
        val prefs = preferencesManager.getPreferencesOnce()
        val url = prefs.poetrySyncUrl
        val result = syncService.fetchRemotePoems(url)
        result.fold(
            onSuccess = { remoteDtos ->
                if (remoteDtos.isEmpty()) {
                    return@fold SyncState.Success(addedCount = 0, updatedCount = 0)
                }
                val existingMap = poemDao.getAllPoemsOnce().associateBy { it.id }
                var addedCount = 0
                var updatedCount = 0
                val mergedEntities = mutableListOf<PoemEntity>()

                for (dto in remoteDtos) {
                    val existing = existingMap[dto.id.trim()]
                    if (existing == null) {
                        addedCount++
                        mergedEntities.add(dto.toEntity(markAsNew = true))
                    } else if (existing.urdu != dto.urdu.trim() ||
                        existing.roman != dto.roman.trim() ||
                        existing.category != dto.category.trim() ||
                        existing.type != dto.type.trim()
                    ) {
                        updatedCount++
                        mergedEntities.add(
                            dto.toEntity(
                                preserveFavorite = existing.isFavorite,
                                preserveCollection = existing.collectionName,
                                preserveViewCount = existing.viewCount,
                                preserveLastReadAt = existing.lastReadAt,
                                markAsNew = existing.isNew
                            )
                        )
                    }
                }

                if (mergedEntities.isNotEmpty()) {
                    poemDao.insertAll(mergedEntities)
                }
                preferencesManager.setLastSyncTimestamp(System.currentTimeMillis())
                SyncState.Success(addedCount = addedCount, updatedCount = updatedCount)
            },
            onFailure = { err ->
                val message = when {
                    err.message?.contains("HTTP 404") == true ->
                        "Remote poetry feed not found (404). Using offline archive."
                    err is java.net.UnknownHostException || err is java.net.ConnectException ->
                        "Offline mode: showing saved poetry."
                    else ->
                        "Sync unavailable (${err.message ?: "network error"}). Showing offline archive."
                }
                SyncState.Error(message)
            }
        )
    }

    suspend fun toggleFavorite(poemId: String, targetCollection: String? = null) = withContext(Dispatchers.IO) {
        val current = poemDao.getPoemById(poemId) ?: return@withContext
        val newFav = if (targetCollection != null) true else !current.isFavorite
        val collection = targetCollection ?: current.collectionName.ifBlank { "General" }
        poemDao.insertCollection(FavoriteCollectionEntity(name = collection))
        poemDao.updateFavorite(poemId, newFav, collection)
    }

    suspend fun assignToCollection(poemId: String, collectionName: String) = withContext(Dispatchers.IO) {
        val cleanName = collectionName.trim().ifBlank { "General" }
        poemDao.insertCollection(FavoriteCollectionEntity(name = cleanName))
        poemDao.updateFavorite(poemId, true, cleanName)
    }

    suspend fun createCollection(name: String) = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isNotBlank()) {
            poemDao.insertCollection(FavoriteCollectionEntity(name = clean))
        }
    }

    suspend fun deleteCollection(name: String) = withContext(Dispatchers.IO) {
        if (name != "General") {
            poemDao.resetCollectionToGeneral(name)
            poemDao.deleteCollection(name)
        }
    }

    suspend fun markAsRead(poemId: String) = withContext(Dispatchers.IO) {
        poemDao.markAsRead(poemId, System.currentTimeMillis())
    }

    suspend fun saveCustomPoem(
        urdu: String,
        roman: String,
        category: String,
        type: String,
        author: String = "You",
        isFavorite: Boolean = false
    ): Poem = withContext(Dispatchers.IO) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val entity = PoemEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            category = category,
            type = type,
            urdu = urdu.trim(),
            roman = roman.trim(),
            author = author.trim().ifBlank { "MR DEVIL" },
            dateAdded = today,
            isFavorite = isFavorite,
            isNew = false,
            isUserCreated = true,
            collectionName = "General",
            viewCount = 0,
            lastReadAt = System.currentTimeMillis()
        )
        poemDao.insert(entity)
        entity.toDomain()
    }

    suspend fun deleteCustomPoem(poemId: String) = withContext(Dispatchers.IO) {
        poemDao.deleteById(poemId)
    }

    suspend fun addRecentSearch(query: String) = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            poemDao.insertRecentSearch(RecentSearchEntity(query = trimmed))
        }
    }

    suspend fun removeRecentSearch(query: String) = withContext(Dispatchers.IO) {
        poemDao.deleteRecentSearch(query)
    }

    suspend fun clearRecentSearches() = withContext(Dispatchers.IO) {
        poemDao.clearRecentSearches()
    }

    suspend fun clearCacheAndResetFromAssets() = withContext(Dispatchers.IO) {
        poemDao.deleteCachedNonFavoritePoems()
        poemDao.clearNewBadges()
        seedFromAssets()
    }

    suspend fun exportFavoritesAsText(): String = withContext(Dispatchers.IO) {
        val favs = poemDao.getAllPoemsOnce().filter { it.isFavorite }
        if (favs.isEmpty()) return@withContext ""
        buildString {
            appendLine("MR DEVIL Poetry — Saved Favorites")
            appendLine("================================")
            appendLine()
            favs.forEachIndexed { idx, poem ->
                appendLine("${idx + 1}. [${poem.category} • ${poem.type}] (${poem.collectionName})")
                appendLine(poem.urdu)
                if (poem.roman.isNotBlank()) {
                    appendLine(poem.roman)
                }
                appendLine("— ${poem.author}")
                appendLine()
            }
        }
    }

    suspend fun getPoemOfTheDay(): Poem? = withContext(Dispatchers.IO) {
        val all = poemDao.getAllPoemsOnce()
        if (all.isEmpty()) return@withContext null
        val dayIndex = (System.currentTimeMillis() / (1000L * 60L * 60L * 24L)).toInt()
        val sorted = all.sortedBy { it.id }
        sorted[Math.floorMod(dayIndex, sorted.size)].toDomain()
    }
}
