package com.passvault.app.data

import android.content.Context

enum class ThemeMode(val label: String) {
    System("Follow the phone"),
    Light("Light"),
    Dark("Dark"),
}

enum class SortOrder(val label: String) {
    Category("Folder"),
    Recent("Last changed"),
    Alphabetical("A to Z"),
}

/** Everything the settings screen changes, kept in one place. */
data class Settings(
    val theme: ThemeMode = ThemeMode.System,
    val autoLockSeconds: Int = 60,
    val clipboardSeconds: Int = 30,
    val sort: SortOrder = SortOrder.Category,
    val defaultLength: Int = 16,
    val lastBackupAt: Long = 0L,
)

class Preferences(context: Context) {

    private val prefs = context.getSharedPreferences("passvault.settings", Context.MODE_PRIVATE)

    fun read(): Settings = Settings(
        theme = ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) }
            ?: ThemeMode.System,
        autoLockSeconds = prefs.getInt(KEY_AUTO_LOCK, 60),
        clipboardSeconds = prefs.getInt(KEY_CLIPBOARD, 30),
        sort = SortOrder.entries.firstOrNull { it.name == prefs.getString(KEY_SORT, null) }
            ?: SortOrder.Category,
        defaultLength = prefs.getInt(KEY_LENGTH, 16),
        lastBackupAt = prefs.getLong(KEY_LAST_BACKUP, 0L),
    )

    fun write(settings: Settings) {
        prefs.edit()
            .putString(KEY_THEME, settings.theme.name)
            .putInt(KEY_AUTO_LOCK, settings.autoLockSeconds)
            .putInt(KEY_CLIPBOARD, settings.clipboardSeconds)
            .putString(KEY_SORT, settings.sort.name)
            .putInt(KEY_LENGTH, settings.defaultLength)
            .putLong(KEY_LAST_BACKUP, settings.lastBackupAt)
            .apply()
    }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_AUTO_LOCK = "autoLockSeconds"
        const val KEY_CLIPBOARD = "clipboardSeconds"
        const val KEY_SORT = "sort"
        const val KEY_LENGTH = "defaultLength"
        const val KEY_LAST_BACKUP = "lastBackupAt"
    }
}
