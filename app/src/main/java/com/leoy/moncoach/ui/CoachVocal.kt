package com.leoy.moncoach.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Coach vocal 100 % hors-ligne basé sur `TextToSpeech` natif Android.
 * Ne lève jamais d'exception sur les appareils sans moteur TTS ou sous Robolectric.
 */
class CoachVocal(context: Context) {

    private var tts: TextToSpeech? = null
    private var pret = false

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        tts?.language = Locale.CANADA_FRENCH
                        tts?.setSpeechRate(1.05f)
                        pret = true
                    } catch (_: Exception) {
                        pret = false
                    }
                }
            }
        } catch (_: Exception) {
            tts = null
            pret = false
        }
    }

    fun parler(texte: String, urgent: Boolean = false) {
        if (!pret || texte.isBlank()) return
        try {
            val mode = if (urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(texte, mode, null, "moncoach-${System.nanoTime()}")
        } catch (_: Exception) { }
    }

    fun fermer() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) { }
        tts = null
        pret = false
    }
}
