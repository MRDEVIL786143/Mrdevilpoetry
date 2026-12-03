package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores the user's Gemini API key locally using EncryptedSharedPreferences (AES256-GCM).
 * Never logs, never hardcodes, and never transmits the key anywhere other than the direct
 * Gemini API request header when requested by the user.
 */
class SecureKeyStorage(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            PREFS_FILE_NAME,
            masterKeyAlias,
            context.applicationContext,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _hasApiKey = MutableStateFlow(false)
    val hasApiKey: StateFlow<Boolean> = _hasApiKey.asStateFlow()

    init {
        _hasApiKey.value = !getApiKey().isNullOrBlank()
    }

    fun getApiKey(): String? {
        return try {
            prefs.getString(KEY_GEMINI_API, null)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    fun saveApiKey(key: String) {
        val trimmed = key.trim()
        prefs.edit().putString(KEY_GEMINI_API, trimmed).apply()
        _hasApiKey.value = trimmed.isNotBlank()
    }

    fun removeApiKey() {
        prefs.edit().remove(KEY_GEMINI_API).apply()
        _hasApiKey.value = false
    }

    companion object {
        private const val PREFS_FILE_NAME = "mr_devil_secure_prefs"
        private const val KEY_GEMINI_API = "gemini_api_key"
    }
}
