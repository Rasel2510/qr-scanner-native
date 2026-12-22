package com.ayesha.qr.data

import android.content.Context

/** Light, dark, or following the phone. Remembered. */
enum class ThemeMode {
    System,
    Light,
    Dark,
    ;

    val next: ThemeMode get() = entries[(ordinal + 1) % entries.size]

    companion object {
        private const val PREFS = "settings"
        private const val KEY = "theme_mode"

        fun load(context: Context): ThemeMode =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
                ?.let { name -> entries.firstOrNull { it.name == name } } ?: System

        fun save(context: Context, mode: ThemeMode) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
        }
    }
}
