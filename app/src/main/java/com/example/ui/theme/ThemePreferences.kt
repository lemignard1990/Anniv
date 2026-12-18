package com.example.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppThemeMode(val code: String, val labelFr: String) {
    SYSTEM("SYSTEM", "Système"),
    LIGHT("LIGHT", "Clair"),
    DARK("DARK", "Sombre");

    companion object {
        fun fromCode(raw: String?): AppThemeMode =
            entries.firstOrNull { it.code == raw } ?: SYSTEM
    }
}

class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromCode(prefs.getString(KEY_THEME_MODE, AppThemeMode.LIGHT.code))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
        _themeMode.value = mode
    }

    private companion object {
        const val PREFS_NAME = "annivequipe_theme_prefs"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
