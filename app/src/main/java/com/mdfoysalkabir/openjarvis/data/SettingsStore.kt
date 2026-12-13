package com.mdfoysalkabir.openjarvis.data

import android.content.Context

/**
 * Small on-device settings store.
 *
 * Note: this is a personal prototype store. The API key stays on the
 * device and is never committed to git, but it is not encrypted yet.
 */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("open_jarvis_settings", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "").orEmpty()
        set(value) = prefs.edit().putString(KEY_API_KEY, value.trim()).apply()

    var model: String
        get() = prefs.getString(KEY_MODEL, DEFAULT_MODEL).orEmpty().ifEmpty { DEFAULT_MODEL }
        set(value) = prefs.edit().putString(KEY_MODEL, value.trim()).apply()

    var speakReplies: Boolean
        get() = prefs.getBoolean(KEY_SPEAK_REPLIES, true)
        set(value) = prefs.edit().putBoolean(KEY_SPEAK_REPLIES, value).apply()

    companion object {
        const val DEFAULT_MODEL = "gemini-flash-latest"
        private const val KEY_API_KEY = "gemini_api_key"
        private const val KEY_MODEL = "gemini_model"
        private const val KEY_SPEAK_REPLIES = "speak_replies"
    }
}
