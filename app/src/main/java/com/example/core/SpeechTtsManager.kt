package com.example.core

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class SpeechTtsManager(context: Context) {
    private var ready = false
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setSpeechRate(1.03f)
                tts?.setPitch(0.96f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        GhostlyRuntimeBus.updateAssistant { it.copy(isSpeaking = true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        GhostlyRuntimeBus.updateAssistant { it.copy(isSpeaking = false) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        GhostlyRuntimeBus.updateAssistant { it.copy(isSpeaking = false) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        GhostlyRuntimeBus.updateAssistant { it.copy(isSpeaking = false) }
                    }
                })
                ready = true
            }
        }
    }

    fun speak(text: String) {
        if (!ready || text.isBlank()) return
        val clean = text
            .replace(Regex("[*_`#]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isEmpty()) return
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "ghostly_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
        GhostlyRuntimeBus.updateAssistant { it.copy(isSpeaking = false) }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        GhostlyRuntimeBus.updateAssistant { it.copy(isSpeaking = false) }
    }
}
