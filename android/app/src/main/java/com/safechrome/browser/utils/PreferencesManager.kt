package com.safechrome.browser.utils

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("safechrome_prefs", Context.MODE_PRIVATE)
    }

    var homeUrl: String
        get() = prefs.getString("homeUrl", "https://www.google.com") ?: "https://www.google.com"
        set(value) = prefs.edit().putString("homeUrl", value).apply()

    var isDesktopMode: Boolean
        get() = prefs.getBoolean("isDesktopMode", false)
        set(value) = prefs.edit().putBoolean("isDesktopMode", value).apply()

    var fontSize: Int
        get() = prefs.getInt("fontSize", 18)
        set(value) = prefs.edit().putInt("fontSize", value).apply()

    var readingTheme: String
        get() = prefs.getString("readingTheme", "LIGHT") ?: "LIGHT"
        set(value) = prefs.edit().putString("readingTheme", value).apply()

    fun clear() {
        prefs.edit().clear().apply()
    }
}
