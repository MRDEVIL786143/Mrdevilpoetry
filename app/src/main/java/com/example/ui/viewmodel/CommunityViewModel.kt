package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.MRDevilPoetryApp
import com.example.data.local.PreferencesManager
import com.example.data.repository.CommunityRepository
import com.example.data.repository.PoetryRepository
import com.example.domain.model.CommunityFeedSort
import com.example.domain.model.CommunityPoem
import com.example.domain.model.CommunityUiState
import com.example.domain.model.ReportReason
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CommunityViewModel(
    app: Application,
    private val communityRepository: CommunityRepository,
    private val poetryRepository: PoetryRepository,
    private val preferencesManager: PreferencesManager
) : AndroidViewModel(app) {

    private val _uiState = MutableStateFlow(
        CommunityUiState(isConfigured = communityRepository.isConfigured())
    )
    val uiState: StateFlow<CommunityUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedName = preferencesManager.preferencesFlow.first().communityDisplayName
            _uiState.update { it.copy(displayName = savedName) }
            if (communityRepository.isConfigured()) {
                refreshFeed()
            }
        }
    }

    fun refreshFeed() {
        val configured = communityRepository.isConfigured()
        if (!configured) {
            _uiState.update { it.copy(isConfigured = false, isLoading = false, errorMessage = null) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isConfigured = true, isLoading = true, errorMessage = null) }
            val sort = _uiState.value.sort
            val cat = _uiState.value.selectedCategory
            val uid = communityRepository.ensureSignedInUid().getOrNull()
            communityRepository.fetchFeed(sort, cat)
                .onSuccess { poems ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUid = uid,
                            poems = poems,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to load Community feed right now."
                        )
                    }
                }
        }
    }

    fun setSort(sort: CommunityFeedSort) {
        if (_uiState.value.sort == sort) return
        _uiState.update { it.copy(sort = sort) }
        refreshFeed()
    }

    fun selectCategory(category: String?) {
        _uiState.update { it.copy(selectedCategory = category) }
        refreshFeed()
    }

    fun publishPoem(
        displayName: String,
        category: String,
        type: String,
        urdu: String,
        roman: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isPosting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPosting = true, errorMessage = null, statusMessage = null) }
            val cleanName = displayName.trim()
            if (cleanName.isNotBlank()) {
                preferencesManager.setCommunityDisplayName(cleanName)
            }
            communityRepository.createPost(
                displayName = cleanName,
                category = category,
                type = type,
                urdu = urdu,
                roman = roman
            ).onSuccess { newPoem ->
                _uiState.update { state ->
                    state.copy(
                        isPosting = false,
                        displayName = cleanName,
                        poems = listOf(newPoem) + state.poems,
                        statusMessage = "Published to Community."
                    )
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPosting = false,
                        errorMessage = err.message ?: "Could not publish post."
                    )
                }
            }
        }
    }

    fun toggleLike(poemId: String) {
        viewModelScope.launch {
            communityRepository.toggleLike(poemId)
                .onSuccess { (likedNow, updatedCount) ->
                    _uiState.update { state ->
                        state.copy(
                            poems = state.poems.map { poem ->
                                if (poem.id == poemId) {
                                    poem.copy(isLikedByMe = likedNow, likesCount = updatedCount)
                                } else {
                                    poem
                                }
                            }
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Failed to update like.") }
                }
        }
    }

    fun reportPoem(poemId: String, reason: ReportReason) {
        viewModelScope.launch {
            communityRepository.reportPoem(poemId, reason)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            poems = state.poems.filterNot { it.id == poemId },
                            statusMessage = "Report submitted. Thank you for keeping Community respectful."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Could not submit report.") }
                }
        }
    }

    fun deleteOwnPost(poemId: String) {
        viewModelScope.launch {
            communityRepository.deleteOwnPost(poemId)
                .onSuccess {
                    _uiState.update { state ->
                        state.copy(
                            poems = state.poems.filterNot { it.id == poemId },
                            statusMessage = "Post removed from Community."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Could not delete post.") }
                }
        }
    }

    fun saveToFavorites(poem: CommunityPoem) {
        viewModelScope.launch {
            poetryRepository.saveCommunityPoemLocally(
                remoteId = poem.id,
                urdu = poem.urdu,
                roman = poem.roman,
                category = poem.category,
                type = poem.type,
                authorName = poem.authorName,
                dateAdded = poem.dateAdded
            )
            _uiState.update { it.copy(statusMessage = "Saved to Favorites.") }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MRDevilPoetryApp
                val c = app.container
                CommunityViewModel(
                    app = app,
                    communityRepository = c.communityRepository,
                    poetryRepository = c.repository,
                    preferencesManager = c.preferencesManager
                )
            }
        }
    }
}
