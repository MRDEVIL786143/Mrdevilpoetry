package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.MRDevilPoetryApp
import com.example.data.local.SecureKeyStorage
import com.example.data.remote.GeminiApiClient
import com.example.data.repository.PoetryRepository
import com.example.domain.model.FillLibraryProgress
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeminiResult
import com.example.domain.model.GeneratedSher
import com.example.domain.model.Poem
import com.example.domain.model.PoemCategories
import com.example.worker.FillLibraryController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GeminiUiState(
    val selectedCategory: String = PoemCategories.all.first(),
    val selectedMood: String = "Soulful & Deep",
    val isGenerating: Boolean = false,
    val generatedShers: List<GeneratedSher> = emptyList(),
    val savedIndices: Set<Int> = emptySet(),
    val errorType: GeminiErrorType? = null,
    val errorMessage: String? = null
)

class GeminiViewModel(
    private val geminiApiClient: GeminiApiClient,
    private val repository: PoetryRepository,
    private val secureKeyStorage: SecureKeyStorage,
    private val fillLibraryController: FillLibraryController
) : ViewModel() {

    val hasApiKey: StateFlow<Boolean> = secureKeyStorage.hasApiKey
    val fillLibraryProgress: StateFlow<FillLibraryProgress> = fillLibraryController.progress

    private val _uiState = MutableStateFlow(GeminiUiState())
    val uiState: StateFlow<GeminiUiState> = _uiState.asStateFlow()

    val moods = listOf(
        "Soulful & Deep",
        "Heartbroken",
        "Romantic & Soft",
        "Fierce & Confident",
        "Hopeful & Healing",
        "Witty & Playful",
        "Devotional & Humble",
        "Nostalgic"
    )

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun selectMood(mood: String) {
        _uiState.update { it.copy(selectedMood = mood) }
    }

    fun generate() {
        val current = _uiState.value
        if (current.isGenerating) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    errorType = null,
                    errorMessage = null,
                    savedIndices = emptySet()
                )
            }
            when (val res = geminiApiClient.generateShayari(current.selectedCategory, current.selectedMood)) {
                is GeminiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            generatedShers = res.shers,
                            errorType = null,
                            errorMessage = null
                        )
                    }
                }
                is GeminiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            errorType = res.type,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    fun saveSherToLibrary(index: Int, sher: GeneratedSher, onSaved: (Poem) -> Unit = {}) {
        viewModelScope.launch {
            val saved = repository.saveCustomPoem(
                urdu = sher.urdu,
                roman = sher.roman,
                category = sher.category,
                type = sher.type,
                author = "MR DEVIL • AI Studio",
                isFavorite = true
            )
            _uiState.update { it.copy(savedIndices = it.savedIndices + index) }
            onSaved(saved)
        }
    }

    fun startFillLibrary(categories: List<String>, count: Int) {
        fillLibraryController.start(categories, count)
    }

    fun pauseFillLibrary() {
        fillLibraryController.pause()
    }

    fun resumeFillLibrary() {
        fillLibraryController.resume()
    }

    fun stopFillLibrary() {
        fillLibraryController.stop()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MRDevilPoetryApp
                val c = app.container
                GeminiViewModel(
                    geminiApiClient = c.geminiApiClient,
                    repository = c.repository,
                    secureKeyStorage = c.secureKeyStorage,
                    fillLibraryController = c.fillLibraryController
                )
            }
        }
    }
}
