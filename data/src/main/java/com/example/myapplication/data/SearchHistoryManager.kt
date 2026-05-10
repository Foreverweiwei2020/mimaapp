package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

private const val SEARCH_PREFS_NAME = "search_prefs_encrypted"
private const val KEY_SEARCH_HISTORY = "search_history"
private const val MAX_HISTORY_SIZE = 20

object SearchHistoryManager {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = EncryptedSharedPreferences.create(
            context,
            SEARCH_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun getHistory(): List<String> {
        return try {
            val saved = prefs.getString(KEY_SEARCH_HISTORY, null) ?: return emptyList()
            saved.split("|||").filter { it.isNotBlank() }.take(MAX_HISTORY_SIZE)
        } catch (e: Exception) {
            AppLogger.e("SearchHistoryManager: failed to get history", e)
            emptyList()
        }
    }

    fun addQuery(query: String) {
        try {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return
            val current = getHistory().toMutableList()
            current.removeAll { it.equals(trimmed, ignoreCase = true) }
            current.add(0, trimmed)
            val limited = current.take(MAX_HISTORY_SIZE)
            prefs.edit().putString(KEY_SEARCH_HISTORY, limited.joinToString("|||")).apply()
        } catch (e: Exception) {
            AppLogger.e("SearchHistoryManager: failed to add query", e)
        }
    }

    fun removeQuery(query: String) {
        try {
            val current = getHistory().toMutableList()
            current.removeAll { it.equals(query, ignoreCase = true) }
            prefs.edit().putString(KEY_SEARCH_HISTORY, current.joinToString("|||")).apply()
        } catch (e: Exception) {
            AppLogger.e("SearchHistoryManager: failed to remove query", e)
        }
    }

    fun clearHistory() {
        try {
            prefs.edit().remove(KEY_SEARCH_HISTORY).apply()
        } catch (e: Exception) {
            AppLogger.e("SearchHistoryManager: failed to clear history", e)
        }
    }
}
