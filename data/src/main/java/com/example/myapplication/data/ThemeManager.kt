package com.example.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val THEME_PREFS_NAME = "theme_prefs"
private const val KEY_DARK_THEME = "dark_theme"

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

object ThemeManager {
    private lateinit var prefs: SharedPreferences

    private val _themeModeFlow = MutableStateFlow(ThemeMode.SYSTEM)
    val themeModeFlow: StateFlow<ThemeMode> = _themeModeFlow.asStateFlow()

    private val _isDarkThemeFlow = MutableStateFlow<Boolean?>(null)
    fun isDarkThemeFlow(): StateFlow<Boolean?> = _isDarkThemeFlow.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(THEME_PREFS_NAME, Context.MODE_PRIVATE)
        _themeModeFlow.value = themeMode
        _isDarkThemeFlow.value = isDarkTheme()
    }

    var themeMode: ThemeMode
        get() {
            val value = prefs.getInt(KEY_DARK_THEME, ThemeMode.SYSTEM.ordinal)
            return ThemeMode.entries.getOrElse(value) { ThemeMode.SYSTEM }
        }
        set(value) {
            prefs.edit().putInt(KEY_DARK_THEME, value.ordinal).apply()
            _themeModeFlow.value = value
            _isDarkThemeFlow.value = isDarkTheme()
        }

    fun isDarkTheme(): Boolean? {
        return when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> null
        }
    }
}
