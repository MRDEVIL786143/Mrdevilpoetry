package com.example.data.repository

import android.content.Context
import android.util.JsonWriter
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.example.data.local.CategoryCountRow
import com.example.data.local.FavoriteCollectionEntity
import com.example.data.local.PoemDao
import com.example.data.local.PoemEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.RecentSearchEntity
import com.example.data.remote.PoemDto
import com.example.data.remote.PoetrySyncService
import com.example.domain.model.GeneratedSher
import com.example.domain.model.Poem
import com.example.domain.model.PoemSources
import com.example.domain.model.SortOrder
import com.example.domain.model.SyncState
import com.example.domain.util.UrduNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.security.MessageDigest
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

    val totalCount: Flow<Int> = poemDao.observeTotalCount()

    val categoryCounts: Flow<Map<String, Int>> = poemDao.observeCategoryCounts().map { rows ->
        rows.associate { it.category to it.count }
    }

    val allPoemsPreview: Flow<List<Poem>> = poemDao.observeAllPoemsPreview().map { list ->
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

    fun pagedExplorePoems(
        category: String?,
        type: String?,
        sortOrder: SortOrder,
        includeClassic: Boolean,
        includeGenerated: Boolean,
        includeCommunity: Boolean
    ): Flow<PagingData<Poem>> {
        return Pager(
            config = PagingConfig(
                pageSize = 30,
                prefetchDistance = 12,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                when (sortOrder) {
                    SortOrder.NEWEST -> poemDao.pagingExploreNewest(
                        category = category,
                        type = type,
                        includeClassic = includeClassic,
                        includeGenerated = includeGenerated,
                        includeCommunity = includeCommunity
                    )
                    SortOrder.POPULAR -> poemDao.pagingExplorePopular(
                        category = category,
                        type = type,
                        includeClassic = includeClassic,
                        includeGenerated = includeGenerated,
                        includeCommunity = includeCommunity
                    )
                }
            }
        ).flow.map { pagingData -> pagingData.map { it.toDomain() } }
    }

    fun searchPoems(query: String): Flow<List<Poem>> {
        return poemDao.searchPoems(query.trim()).map { list -> list.map { it.toDomain() } }
    }

    fun observePoemById(id: String): Flow<Poem?> = poemDao.observePoemById(id).map { it?.toDomain() }

    suspend fun getPoemById(id: String): Poem? = withContext(Dispatchers.IO) {
        poemDao.getPoemById(id)?.toDomain()
    }

    suspend fun getReaderContextPoems(poemId: String): List<Poem> = withContext(Dispatchers.IO) {
        val target = poemDao.getPoemById(poemId)?.toDomain() ?: return@withContext emptyList()
        val neighbors = poemDao.getNeighborsInCategory(target.category, limit = 60).map { it.toDomain() }
        if (neighbors.any { it.id == target.id }) {
            neighbors
        } else {
            listOf(target) + neighbors
        }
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
            entities.chunked(500).forEach { chunk ->
                poemDao.insertAll(chunk)
            }
            preferencesManager.setSeeded(true)
        }
    }

    suspend fun syncFromRemote(
        onProgress: suspend (processed: Int, estimatedTotal: Int, statusText: String) -> Unit = { _, _, _ -> }
    ): SyncState = withContext(Dispatchers.IO) {
        val prefs = preferencesManager.getPreferencesOnce()
        val url = prefs.poetrySyncUrl
        val resumeOffset = if (prefs.syncResumeUrl == url) prefs.syncParsedOffset else 0

        val existingMap = poemDao.getAllSyncMeta().associateBy { it.id }.toMutableMap()
        val existingNormSet = poemDao.getAllNormalizedUrdu().toHashSet()
        var addedCount = 0
        var updatedCount = 0

        val result = syncService.streamDownloadAndParse(
            context = context,
            url = url,
            resumeFromEntryIndex = resumeOffset,
            chunkSize = 500,
            onProgress = onProgress,
            onChunk = { chunkDtos, endIndex ->
                val toInsert = ArrayList<PoemEntity>(chunkDtos.size)
                for (dto in chunkDtos) {
                    val cleanId = dto.id.trim()
                    val normUrdu = UrduNormalizer.normalize(dto.urdu)
                    val existing = existingMap[cleanId]
                    if (existing == null) {
                        if (normUrdu.isNotEmpty() && normUrdu in existingNormSet) {
                            continue
                        }
                        addedCount++
                        if (normUrdu.isNotEmpty()) existingNormSet.add(normUrdu)
                        val entity = dto.toEntity(markAsNew = true)
                        toInsert.add(entity)
                    } else if (existing.urdu != dto.urdu.trim() ||
                        existing.roman != dto.roman.trim() ||
                        existing.category != dto.category.trim() ||
                        existing.type != dto.type.trim()
                    ) {
                        updatedCount++
                        toInsert.add(
                            dto.toEntity(
                                preserveFavorite = existing.isFavorite,
                                preserveCollection = existing.collectionName,
                                preserveViewCount = existing.viewCount,
                                preserveLastReadAt = existing.lastReadAt,
                                markAsNew = existing.isNew,
                                preserveHidden = existing.isHidden
                            )
                        )
                    }
                }
                if (toInsert.isNotEmpty()) {
                    poemDao.insertAll(toInsert)
                }
                preferencesManager.setSyncCheckpoint(url, endIndex)
            }
        )

        result.fold(
            onSuccess = {
                preferencesManager.setSyncCheckpoint("", 0)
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
                        "Sync paused (${err.message ?: "network error"}). Will resume automatically."
                }
                SyncState.Error(message)
            }
        )
    }

    /**
     * Inserts Gemini-generated shers with strict Urdu text deduplication and source = "generated".
     * Returns pair of (addedCount, skippedDuplicateCount).
     */
    suspend fun insertGeneratedShersDeduplicated(
        shers: List<GeneratedSher>,
        author: String = "MR DEVIL"
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val toInsert = mutableListOf<PoemEntity>()
        val batchNorms = HashSet<String>()
        var skipped = 0

        for (sher in shers) {
            val cleanUrdu = sher.urdu.trim()
            val norm = UrduNormalizer.normalize(cleanUrdu)
            if (norm.length < 8 || norm in batchNorms || poemDao.existsByNormalizedUrdu(norm)) {
                skipped++
                continue
            }
            batchNorms.add(norm)
            val hash = sha1Prefix(norm)
            toInsert.add(
                PoemEntity(
                    id = "gen_$hash",
                    category = sher.category,
                    type = sher.type,
                    urdu = cleanUrdu,
                    roman = sher.roman.trim(),
                    author = author,
                    dateAdded = today,
                    isFavorite = false,
                    isNew = true,
                    isUserCreated = false,
                    collectionName = "General",
                    viewCount = 0,
                    lastReadAt = 0L,
                    source = PoemSources.GENERATED,
                    normalizedUrdu = norm,
                    isHidden = false
                )
            )
        }

        if (toInsert.isNotEmpty()) {
            poemDao.insertAll(toInsert)
        }
        Pair(toInsert.size, skipped)
    }

    suspend fun saveCommunityPoemLocally(
        remoteId: String,
        urdu: String,
        roman: String,
        category: String,
        type: String,
        authorName: String,
        dateAdded: String
    ): Poem = withContext(Dispatchers.IO) {
        val norm = UrduNormalizer.normalize(urdu)
        val displayAuthor = if (authorName.startsWith("by ")) authorName else "by $authorName"
        val entity = PoemEntity(
            id = "comm_$remoteId",
            category = category,
            type = type,
            urdu = urdu.trim(),
            roman = roman.trim(),
            author = displayAuthor,
            dateAdded = dateAdded,
            isFavorite = true,
            isNew = false,
            isUserCreated = false,
            collectionName = "Community",
            viewCount = 1,
            lastReadAt = System.currentTimeMillis(),
            source = PoemSources.COMMUNITY,
            normalizedUrdu = norm,
            isHidden = false
        )
        poemDao.insertCollection(FavoriteCollectionEntity(name = "Community"))
        poemDao.insert(entity)
        entity.toDomain()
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
        author: String = "MR DEVIL",
        isFavorite: Boolean = false,
        source: String = PoemSources.GENERATED
    ): Poem = withContext(Dispatchers.IO) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val cleanUrdu = urdu.trim()
        val entity = PoemEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            category = category,
            type = type,
            urdu = cleanUrdu,
            roman = roman.trim(),
            author = author.trim().ifBlank { "MR DEVIL" },
            dateAdded = today,
            isFavorite = isFavorite,
            isNew = false,
            isUserCreated = true,
            collectionName = "General",
            viewCount = 0,
            lastReadAt = System.currentTimeMillis(),
            source = source,
            normalizedUrdu = UrduNormalizer.normalize(cleanUrdu),
            isHidden = false
        )
        poemDao.insert(entity)
        entity.toDomain()
    }

    suspend fun deleteOrHidePoem(poem: Poem) = withContext(Dispatchers.IO) {
        if (poem.isUserCreated || poem.source == PoemSources.GENERATED) {
            poemDao.deleteById(poem.id)
        } else {
            poemDao.hidePoem(poem.id)
        }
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
        preferencesManager.setSyncCheckpoint("", 0)
        seedFromAssets()
    }

    suspend fun exportFavoritesAsText(): String = withContext(Dispatchers.IO) {
        val favs = poemDao.getFavoritesOnce()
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

    /**
     * Streams the entire local Room library to an export file `poetry.json` in chunks of 500
     * so even 10,000+ poems export without memory pressure.
     */
    suspend fun exportLibraryAsPoetryJson(): File = withContext(Dispatchers.IO) {
        val exportDir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "poetry.json")
        JsonWriter(BufferedWriter(OutputStreamWriter(FileOutputStream(file), Charsets.UTF_8))).use { writer ->
            writer.setIndent("  ")
            writer.beginArray()
            var offset = 0
            val pageSize = 500
            while (true) {
                val page = poemDao.getPoemsPage(limit = pageSize, offset = offset)
                if (page.isEmpty()) break
                for (poem in page) {
                    writer.beginObject()
                    writer.name("id").value(poem.id)
                    writer.name("category").value(poem.category)
                    writer.name("type").value(poem.type)
                    writer.name("urdu").value(poem.urdu)
                    writer.name("roman").value(poem.roman)
                    writer.name("author").value(poem.author)
                    writer.name("dateAdded").value(poem.dateAdded)
                    writer.name("isFavorite").value(poem.isFavorite)
                    writer.name("source").value(poem.source)
                    writer.endObject()
                }
                offset += page.size
                if (page.size < pageSize) break
            }
            writer.endArray()
        }
        file
    }

    suspend fun getPoemOfTheDay(): Poem? = withContext(Dispatchers.IO) {
        val total = poemDao.getPoemCount()
        if (total <= 0) return@withContext null
        val dayIndex = (System.currentTimeMillis() / (1000L * 60L * 60L * 24L)).toInt()
        val offset = Math.floorMod(dayIndex, total)
        val id = poemDao.getPoemIdAtOffset(offset) ?: return@withContext null
        poemDao.getPoemById(id)?.toDomain()
    }

    private fun sha1Prefix(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.take(6).joinToString("") { "%02x".format(it) }
    }
}
