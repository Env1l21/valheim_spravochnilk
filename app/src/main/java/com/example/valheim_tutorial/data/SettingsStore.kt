package com.example.valheim_tutorial.data

import android.content.Context

object SettingsStore {
    private const val PREFS = "app_settings"
    private const val KEY_THEME = "theme" // dark/light
    private const val KEY_TEXT_SIZE = "text_size" // 12,14,16
    private const val KEY_SHOW_IMAGES = "show_images"
    private const val KEY_RANDOM_ON_START = "random_on_start"

    fun isDark(context: Context): Boolean =
        prefs(context).getString(KEY_THEME, "dark") != "light"

    fun setDark(context: Context, dark: Boolean) {
        prefs(context).edit().putString(KEY_THEME, if (dark) "dark" else "light").apply()
    }

    fun textSize(context: Context): Float =
        prefs(context).getInt(KEY_TEXT_SIZE, 12).toFloat()

    fun setTextSize(context: Context, size: Int) {
        prefs(context).edit().putInt(KEY_TEXT_SIZE, size).apply()
    }

    fun showImages(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_IMAGES, true)

    fun setShowImages(context: Context, show: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_IMAGES, show).apply()
    }

    fun randomOnStart(context: Context): Boolean =
        prefs(context).getBoolean(KEY_RANDOM_ON_START, false)

    fun setRandomOnStart(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_RANDOM_ON_START, enabled).apply()
    }

    private const val KEY_DAILY_PAGE = "daily_page"
    private const val KEY_SORT = "list_sort"

    fun dailyPage(context: Context): Boolean = prefs(context).getBoolean(KEY_DAILY_PAGE, false)

    fun setDailyPage(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_DAILY_PAGE, enabled).apply()
    }

    /** Last chosen sort mode in entry lists (enum name). */
    fun sortMode(context: Context): String = prefs(context).getString(KEY_SORT, "NAME_ASC").orEmpty()

    fun setSortMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_SORT, mode).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
