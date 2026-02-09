package com.example.gal

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("gal_settings", Context.MODE_PRIVATE)

    // Theme mode (dark or light)
    var isDarkMode: Boolean
        get() = prefs.getBoolean("is_dark_mode", true)
        set(value) = prefs.edit().putBoolean("is_dark_mode", value).apply()

    // Hidden folders (comma-separated)
    var hiddenFolders: Set<String>
        get() = prefs.getStringSet("hidden_folders", setOf()) ?: setOf()
        set(value) = prefs.edit().putStringSet("hidden_folders", value).apply()

    // Favorite folders
    var favoriteFolders: Set<String>
        get() = prefs.getStringSet("favorite_folders", setOf()) ?: setOf()
        set(value) = prefs.edit().putStringSet("favorite_folders", value).apply()

    // Filters (video, image, gif, raw, svg)
    var filterVideo: Boolean
        get() = prefs.getBoolean("filter_video", true)
        set(value) = prefs.edit().putBoolean("filter_video", value).apply()

    var filterImage: Boolean
        get() = prefs.getBoolean("filter_image", true)
        set(value) = prefs.edit().putBoolean("filter_image", value).apply()

    var filterGif: Boolean
        get() = prefs.getBoolean("filter_gif", true)
        set(value) = prefs.edit().putBoolean("filter_gif", value).apply()

    var filterRaw: Boolean
        get() = prefs.getBoolean("filter_raw", true)
        set(value) = prefs.edit().putBoolean("filter_raw", value).apply()

    var filterSvg: Boolean
        get() = prefs.getBoolean("filter_svg", true)
        set(value) = prefs.edit().putBoolean("filter_svg", value).apply()

    // Sort option (name, date, size)
    var sortOption: String
        get() = prefs.getString("sort_option", "date") ?: "date"
        set(value) = prefs.edit().putString("sort_option", value).apply()

    var sortAscending: Boolean
        get() = prefs.getBoolean("sort_ascending", false)
        set(value) = prefs.edit().putBoolean("sort_ascending", value).apply()

    // Show media names
    var showMediaNames: Boolean
        get() = prefs.getBoolean("show_media_names", true)
        set(value) = prefs.edit().putBoolean("show_media_names", value).apply()
}
