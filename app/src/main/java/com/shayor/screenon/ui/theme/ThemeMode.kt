package com.shayor.screenon.ui.theme

import android.content.Context
import androidx.core.content.edit

/** Which palette the app uses: always light, always dark, or follow the system (the default). */
enum class ThemeMode { LIGHT, AUTO, DARK }

/** Remembers the chosen [ThemeMode]; kept apart from the keep-awake settings, as it's only UI. */
object ThemePrefs {
    private const val PREFS = "ui"
    private const val K_THEME = "theme_mode"

    fun load(c: Context): ThemeMode {
        val saved = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_THEME, null)
        return ThemeMode.entries.firstOrNull { it.name == saved } ?: ThemeMode.AUTO
    }

    fun save(c: Context, mode: ThemeMode) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { putString(K_THEME, mode.name) }
    }
}
