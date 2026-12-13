package com.mdfoysalkabir.openjarvis.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Speaks Jarvis replies out loud using the phone's text-to-speech engine.
 *
 * Tries Bangla (Bangladesh) first, then Bangla, then the device default.
 * If no Bangla voice is installed, the default voice still reads the text,
 * though pronunciation may be off until a Bangla voice is downloaded in
 * the phone's text-to-speech settings.
 */
class SpeechSpeaker(context: Context) {
    private var ready = false
    private var pendingText: String? = null

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            applyBestLocale()
            pendingText?.let { speakNow(it) }
            pendingText = null
        }
    }

    private fun applyBestLocale() {
        val candidates = listOf(
            Locale.forLanguageTag("bn-BD"),
            Locale.forLanguageTag("bn"),
            Locale.getDefault()
        )
        for (locale in candidates) {
            val result = tts.setLanguage(locale)
            if (result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                return
            }
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!ready) {
            pendingText = clean
            return
        }
        speakNow(clean)
    }

    private fun speakNow(text: String) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "open-jarvis-reply")
    }

    fun stop() {
        pendingText = null
        if (ready) tts.stop()
    }

    fun shutdown() {
        pendingText = null
        tts.stop()
        tts.shutdown()
    }
}
