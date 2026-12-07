package com.leoy.moncoach.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Coach vocal 100 % hors-ligne basé sur `TextToSpeech` natif Android.
 * Gère le fallback de langue (`fr-CA` -> `fr` -> défaut), le ducking audio
 * respectueux de la musique et l'arrêt sans course critique.
 */
class CoachVocal(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private var tts: TextToSpeech? = null
    @Volatile private var pret = false
    @Volatile private var ferme = false

    init {
        try {
            val moteur = TextToSpeech(appContext) { status ->
                if (ferme || status != TextToSpeech.SUCCESS) return@TextToSpeech
                try {
                    val instance = tts ?: return@TextToSpeech
                    val locales = listOf(Locale.CANADA_FRENCH, Locale.FRENCH, Locale.getDefault())
                    for (loc in locales) {
                        val code = instance.setLanguage(loc)
                        if (code != TextToSpeech.LANG_MISSING_DATA && code != TextToSpeech.LANG_NOT_SUPPORTED) {
                            break
                        }
                    }
                    instance.setSpeechRate(1.05f)
                    instance.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {}
                        override fun onDone(utteranceId: String?) { relacherFocus() }
                        @Deprecated("Compatibilité API < 21")
                        override fun onError(utteranceId: String?) { relacherFocus() }
                        override fun onError(utteranceId: String?, errorCode: Int) { relacherFocus() }
                    })
                    if (!ferme) pret = true
                } catch (_: Exception) {
                    pret = false
                }
            }
            if (ferme) {
                try { moteur.shutdown() } catch (_: Exception) { }
            } else {
                tts = moteur
            }
        } catch (_: Exception) {
            tts = null
            pret = false
        }
    }

    private fun demanderFocusDuck() {
        try {
            val am = audioManager ?: return
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build().also { focusRequest = it }
            am.requestAudioFocus(req)
        } catch (_: Exception) { }
    }

    private fun relacherFocus() {
        try {
            val am = audioManager ?: return
            val req = focusRequest ?: return
            am.abandonAudioFocusRequest(req)
        } catch (_: Exception) { }
    }

    fun parler(texte: String, urgent: Boolean = false) {
        if (ferme || !pret || texte.isBlank()) return
        try {
            demanderFocusDuck()
            val mode = if (urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(texte, mode, null, "moncoach-${System.nanoTime()}")
        } catch (_: Exception) { }
    }

    fun fermer() {
        ferme = true
        pret = false
        relacherFocus()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) { }
        tts = null
    }
}
