package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.MRDevilPoetryApp
import com.example.data.local.PreferencesManager
import com.example.data.local.SecureKeyStorage
import com.example.data.local.UserPreferences
import com.example.data.remote.GeminiApiClient
import com.example.data.repository.PoetryRepository
import com.example.domain.model.AppThemeMode
import com.example.domain.model.GeminiResult
import com.example.domain.model.Poem
import com.example.domain.model.ReadingTheme
import com.example.domain.model.SortOrder
import com.example.domain.model.SyncState
import com.example.worker.NotificationHelper
import com.example.worker.WorkScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

private data class ExploreFilterState(
    val category: String?,
    val type: String?,
    val sortOrder: SortOrder,
    val includeClassic: Boolean,
    val includeGenerated: Boolean,
    val includeCommunity: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val app: Application,
    private val repository: PoetryRepository,
    private val preferencesManager: PreferencesManager,
    private val secureKeyStorage: SecureKeyStorage,
    private val geminiApiClient: GeminiApiClient
) : AndroidViewModel(app) {

    val preferences: StateFlow<UserPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val totalCount: StateFlow<Int> = repository.totalCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val categoryCounts: StateFlow<Map<String, Int>> = repository.categoryCounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allPoemsPreview: StateFlow<List<Poem>> = repository.allPoemsPreview
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trendingPoems: StateFlow<List<Poem>> = repository.trendingPoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestPoems: StateFlow<List<Poem>> = repository.latestPoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueReadingPoems: StateFlow<List<Poem>> = repository.continueReadingPoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritePoems: StateFlow<List<Poem>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userCreatedPoems: StateFlow<List<Poem>> = repository.userCreatedPoems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collections: StateFlow<List<String>> = repository.collections
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("General"))

    val recentSearches: StateFlow<List<String>> = repository.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasApiKey: StateFlow<Boolean> = secureKeyStorage.hasApiKey

    private val _isInitialLoading = MutableStateFlow(true)
    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()

    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val _poemOfTheDay = MutableStateFlow<Poem?>(null)
    val poemOfTheDay: StateFlow<Poem?> = _poemOfTheDay.asStateFlow()

    // Explore Filters (Paging 3 backed)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _selectedType = MutableStateFlow<String?>(null)
    val selectedType: StateFlow<String?> = _selectedType.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.NEWEST)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _includeClassic = MutableStateFlow(true)
    val includeClassic: StateFlow<Boolean> = _includeClassic.asStateFlow()

    private val _includeGenerated = MutableStateFlow(true)
    val includeGenerated: StateFlow<Boolean> = _includeGenerated.asStateFlow()

    private val _includeCommunity = MutableStateFlow(true)
    val includeCommunity: StateFlow<Boolean> = _includeCommunity.asStateFlow()

    val explorePagedPoems: Flow<PagingData<Poem>> = combine(
        combine(_selectedCategory, _selectedType, _sortOrder) { cat, type, sort -> Triple(cat, type, sort) },
        combine(_includeClassic, _includeGenerated, _includeCommunity) { cl, gen, comm -> Triple(cl, gen, comm) }
    ) { (cat, type, sort), (cl, gen, comm) ->
        ExploreFilterState(
            category = cat,
            type = type,
            sortOrder = sort,
            includeClassic = cl,
            includeGenerated = gen,
            includeCommunity = comm
        )
    }.flatMapLatest { filter ->
        repository.pagedExplorePoems(
            category = filter.category,
            type = filter.type,
            sortOrder = filter.sortOrder,
            includeClassic = filter.includeClassic,
            includeGenerated = filter.includeGenerated,
            includeCommunity = filter.includeCommunity
        )
    }.cachedIn(viewModelScope)

    // Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Poem>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.latestPoems
            } else {
                repository.searchPoems(query)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // API Key test state
    private val _keyTestMessage = MutableStateFlow<String?>(null)
    val keyTestMessage: StateFlow<String?> = _keyTestMessage.asStateFlow()

    private val _isTestingKey = MutableStateFlow(false)
    val isTestingKey: StateFlow<Boolean> = _isTestingKey.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _poemOfTheDay.value = repository.getPoemOfTheDay()
            _isInitialLoading.value = false
            syncPoetry(showNotificationIfAdded = false)
        }
    }

    fun syncPoetry(showNotificationIfAdded: Boolean = true) {
        if (_syncState.value is SyncState.Syncing) return
        viewModelScope.launch {
            _syncState.value = SyncState.Syncing(0, 0, "Connecting to archive...")
            val result = repository.syncFromRemote { processed, estimatedTotal, statusText ->
                _syncState.value = SyncState.Syncing(
                    processedCount = processed,
                    estimatedTotal = estimatedTotal,
                    statusText = statusText
                )
            }
            _syncState.value = result
            _poemOfTheDay.value = repository.getPoemOfTheDay()
            if (showNotificationIfAdded &&
                result is SyncState.Success &&
                result.addedCount > 0 &&
                preferences.value.syncNotificationEnabled
            ) {
                NotificationHelper.showNewPoetrySyncedNotification(app, result.addedCount)
            }
        }
    }

    fun dismissSyncState() {
        _syncState.value = SyncState.Idle
    }

    fun selectExploreCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun selectExploreType(type: String?) {
        _selectedType.value = type
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun toggleSourceFilter(source: String) {
        when (source) {
            "classic" -> {
                val next = !_includeClassic.value
                if (next || _includeGenerated.value || _includeCommunity.value) {
                    _includeClassic.value = next
                }
            }
            "generated" -> {
                val next = !_includeGenerated.value
                if (next || _includeClassic.value || _includeCommunity.value) {
                    _includeGenerated.value = next
                }
            }
            "community" -> {
                val next = !_includeCommunity.value
                if (next || _includeClassic.value || _includeGenerated.value) {
                    _includeCommunity.value = next
                }
            }
        }
    }

    fun resetExploreFilters() {
        _selectedCategory.value = null
        _selectedType.value = null
        _includeClassic.value = true
        _includeGenerated.value = true
        _includeCommunity.value = true
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveSearchQuery(query: String) {
        viewModelScope.launch { repository.addRecentSearch(query) }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch { repository.removeRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }

    fun toggleFavorite(poemId: String, targetCollection: String? = null) {
        viewModelScope.launch {
            repository.toggleFavorite(poemId, targetCollection)
            if (_poemOfTheDay.value?.id == poemId) {
                _poemOfTheDay.value = repository.getPoemById(poemId)
            }
        }
    }

    fun assignToCollection(poemId: String, collectionName: String) {
        viewModelScope.launch {
            repository.assignToCollection(poemId, collectionName)
        }
    }

    fun createCollection(name: String) {
        viewModelScope.launch { repository.createCollection(name) }
    }

    fun deleteCollection(name: String) {
        viewModelScope.launch { repository.deleteCollection(name) }
    }

    fun markPoemAsRead(poemId: String) {
        viewModelScope.launch { repository.markAsRead(poemId) }
    }

    suspend fun getPoemById(poemId: String): Poem? = repository.getPoemById(poemId)

    suspend fun getReaderContextPoems(poemId: String): List<Poem> = repository.getReaderContextPoems(poemId)

    fun saveCustomPoem(
        urdu: String,
        roman: String,
        category: String,
        type: String,
        author: String,
        onSaved: (Poem) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = repository.saveCustomPoem(
                urdu = urdu,
                roman = roman,
                category = category,
                type = type,
                author = author
            )
            onSaved(saved)
        }
    }

    fun deleteCustomPoem(poemId: String) {
        viewModelScope.launch { repository.deleteCustomPoem(poemId) }
    }

    fun deleteOrHidePoem(poem: Poem) {
        viewModelScope.launch {
            repository.deleteOrHidePoem(poem)
            if (_poemOfTheDay.value?.id == poem.id) {
                _poemOfTheDay.value = repository.getPoemOfTheDay()
            }
        }
    }

    // Preferences
    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesManager.setAppThemeMode(mode) }
    }

    fun setReadingTheme(theme: ReadingTheme) {
        viewModelScope.launch { preferencesManager.setReadingTheme(theme) }
    }

    fun setFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { preferencesManager.setFontSizeSp(sizeSp) }
    }

    fun setLineSpacingMultiplier(multiplier: Float) {
        viewModelScope.launch { preferencesManager.setLineSpacingMultiplier(multiplier) }
    }

    fun setShowRomanUrdu(show: Boolean) {
        viewModelScope.launch { preferencesManager.setShowRomanUrdu(show) }
    }

    fun setPoetrySyncUrl(url: String) {
        viewModelScope.launch { preferencesManager.setPoetrySyncUrl(url) }
    }

    fun setSyncNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setSyncNotificationEnabled(enabled) }
    }

    fun setAutoGrow(enabled: Boolean, countPerCategory: Int) {
        viewModelScope.launch {
            preferencesManager.setAutoGrowEnabled(enabled)
            preferencesManager.setAutoGrowCountPerCategory(countPerCategory)
            WorkScheduler.scheduleAutoGrow(app, enabled)
        }
    }

    fun setDailyNotification(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesManager.setDailyNotificationEnabled(enabled)
            preferencesManager.setNotificationTime(hour, minute)
            if (enabled) {
                WorkScheduler.scheduleDailyPoetry(app, hour, minute)
            } else {
                WorkScheduler.cancelDailyPoetry(app)
            }
        }
    }

    fun clearCache(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.clearCacheAndResetFromAssets()
            _poemOfTheDay.value = repository.getPoemOfTheDay()
            onDone()
        }
    }

    suspend fun exportFavoritesText(): String = repository.exportFavoritesAsText()

    suspend fun exportLibraryJsonFile(): File = repository.exportLibraryAsPoetryJson()

    // Secure Gemini API Key controls
    fun getSavedApiKeyForEdit(): String = secureKeyStorage.getApiKey().orEmpty()

    fun saveApiKey(key: String) {
        secureKeyStorage.saveApiKey(key)
        _keyTestMessage.value = "API key encrypted and saved locally."
    }

    fun removeApiKey() {
        secureKeyStorage.removeApiKey()
        _keyTestMessage.value = "API key removed from encrypted storage."
    }

    fun testApiKey(candidateKey: String) {
        viewModelScope.launch {
            _isTestingKey.value = true
            _keyTestMessage.value = null
            when (val res = geminiApiClient.testApiKey(candidateKey)) {
                is GeminiResult.Success -> {
                    _keyTestMessage.value = "Key verified with gemini-2.5-flash."
                }
                is GeminiResult.Error -> {
                    _keyTestMessage.value = res.message
                }
            }
            _isTestingKey.value = false
        }
    }

    fun clearKeyTestMessage() {
        _keyTestMessage.value = null
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MRDevilPoetryApp
                val c = application.container
                MainViewModel(
                    app = application,
                    repository = c.repository,
                    preferencesManager = c.preferencesManager,
                    secureKeyStorage = c.secureKeyStorage,
                    geminiApiClient = c.geminiApiClient
                )
            }
        }
    }
}
