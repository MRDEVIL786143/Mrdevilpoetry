package com.example.di

import android.content.Context
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.local.SecureKeyStorage
import com.example.data.remote.GeminiApiClient
import com.example.data.remote.PoetrySyncService
import com.example.data.repository.CommunityRepository
import com.example.data.repository.PoetryRepository
import com.example.worker.FillLibraryController

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(appContext) }
    val secureKeyStorage: SecureKeyStorage by lazy { SecureKeyStorage(appContext) }
    val syncService: PoetrySyncService by lazy { PoetrySyncService() }

    val repository: PoetryRepository by lazy {
        PoetryRepository(
            context = appContext,
            poemDao = database.poemDao(),
            preferencesManager = preferencesManager,
            syncService = syncService
        )
    }

    val communityRepository: CommunityRepository by lazy {
        CommunityRepository(context = appContext)
    }

    val geminiApiClient: GeminiApiClient by lazy {
        GeminiApiClient(secureKeyStorage = secureKeyStorage)
    }

    val fillLibraryController: FillLibraryController by lazy {
        FillLibraryController(context = appContext)
    }
}
