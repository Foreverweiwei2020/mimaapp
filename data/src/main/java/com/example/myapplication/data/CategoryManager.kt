package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONObject

private const val CATEGORY_PREFS_NAME = "category_prefs"
private const val KEY_CATEGORIES = "categories"
private const val KEY_CATEGORY_COLORS = "category_colors"

@Immutable
data class Category(
    val name: String,
    val color: Color = Color(0xFF3B82F6)
)

object CategoryManager {
    private lateinit var prefs: SharedPreferences

    val defaultCategories = listOf(
        Category("默认", Color(0xFF3B82F6)),
        Category("社交", Color(0xFF1677FF)),
        Category("金融", Color(0xFF07C160)),
        Category("工作", Color(0xFFFF5000)),
        Category("购物", Color(0xFFEA4335)),
        Category("娱乐", Color(0xFF9C27B0)),
        Category("学习", Color(0xFF00BCD4)),
        Category("其他", Color(0xFF607D8B))
    )

    private val defaultColorsMap: Map<String, Color> = defaultCategories.associate { it.name to it.color }

    private var customColorCache: MutableMap<String, Color>? = null
    private var customColorCacheLoaded = false

    private fun ensureCustomColorCache() {
        if (customColorCacheLoaded) return
        customColorCache = mutableMapOf()
        if (!::prefs.isInitialized) {
            customColorCacheLoaded = true
            return
        }
        val colorsJson = prefs.getString(KEY_CATEGORY_COLORS, null) ?: run {
            customColorCacheLoaded = true
            return
        }
        try {
            val json = JSONObject(colorsJson)
            json.keys().forEach { key ->
                val colorInt = json.getInt(key)
                customColorCache?.put(key, Color(colorInt.toULong()))
            }
        } catch (e: Exception) {
            AppLogger.e("CategoryManager: failed to parse custom category colors, resetting", e)
            customColorCacheLoaded = false
            customColorCache = mutableMapOf()
        } finally {
            customColorCacheLoaded = true
        }
    }

    fun init(context: Context) {
        prefs = context.getSharedPreferences(CATEGORY_PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getCategories(): List<String> {
        if (!::prefs.isInitialized) return defaultCategories.map { it.name }
        val saved = prefs.getString(KEY_CATEGORIES, null)
        return if (saved != null) {
            saved.split(",").filter { it.isNotBlank() }
        } else {
            defaultCategories.map { it.name }
        }
    }

    fun addCategory(name: String): Boolean {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return false
        val current = getCategories().toMutableList()
        if (current.any { it.equals(trimmed, ignoreCase = true) }) return false
        current.add(trimmed)
        prefs.edit().putString(KEY_CATEGORIES, current.joinToString(",")).apply()
        return true
    }

    fun removeCategory(name: String) {
        val current = getCategories().toMutableList()
        current.remove(name)
        prefs.edit().putString(KEY_CATEGORIES, current.joinToString(",")).apply()
    }

    fun renameCategory(oldName: String, newName: String): Boolean {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return false
        val current = getCategories().toMutableList()
        val index = current.indexOfFirst { it.equals(oldName, ignoreCase = true) }
        if (index < 0) return false
        if (current.any { it.equals(trimmed, ignoreCase = true) && !it.equals(oldName, ignoreCase = true) }) return false
        current[index] = trimmed
        prefs.edit().putString(KEY_CATEGORIES, current.joinToString(",")).apply()
        return true
    }

    fun getCategoryColor(categoryName: String): Color {
        if (!::prefs.isInitialized) return defaultColorsMap[categoryName] ?: Color(0xFF3B82F6)
        ensureCustomColorCache()
        return customColorCache?.get(categoryName)
            ?: defaultColorsMap[categoryName]
            ?: Color(0xFF3B82F6)
    }

    fun setCategoryColor(categoryName: String, color: Color) {
        if (!::prefs.isInitialized) return
        ensureCustomColorCache()
        customColorCache?.put(categoryName, color)
        val json = JSONObject()
        customColorCache?.forEach { (key, value) ->
            json.put(key, value.value.toInt())
        }
        prefs.edit().putString(KEY_CATEGORY_COLORS, json.toString()).apply()
    }
}
