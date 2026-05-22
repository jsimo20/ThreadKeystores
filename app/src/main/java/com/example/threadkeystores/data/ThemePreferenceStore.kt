package com.example.threadkeystores.data

import android.content.Context

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * SharedPreferences-backed store for the user's theme preference.
 * Read synchronously at process start; written on each MenuScreen toggle.
 */
class ThemePreferenceStore(context: Context) {
    private val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun get(): ThemeMode = when (prefs.getString(KEY, ThemeMode.SYSTEM.name)) {
        ThemeMode.LIGHT.name -> ThemeMode.LIGHT
        ThemeMode.DARK.name -> ThemeMode.DARK
        else -> ThemeMode.SYSTEM
    }

    fun set(mode: ThemeMode) {
        prefs.edit().putString(KEY, mode.name).apply()
    }

    companion object {
        private const val FILE = "theme_prefs"
        private const val KEY = "theme_mode"
    }
}
