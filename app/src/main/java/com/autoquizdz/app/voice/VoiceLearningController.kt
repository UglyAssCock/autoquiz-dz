package com.autoquizdz.app.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VoicePlaybackState {
    IDLE,
    SPEAKING,
    UNAVAILABLE,
}

/**
 * Arabic Text-to-Speech controller for Voice Learning (questions, options, explanations,
 * lessons, and traffic sign descriptions) with Play, Stop/Pause, and Replay support.
 */
class VoiceLearningController(context: Context) {

    private val _state = MutableStateFlow(VoicePlaybackState.IDLE)
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isReady = false
    private var lastSpokenText: String = ""

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts
                    val arDz = Locale("ar", "DZ")
                    val arGeneric = Locale("ar")
                    val resDz = engine?.setLanguage(arDz) ?: TextToSpeech.LANG_NOT_SUPPORTED
                    val res = if (resDz == TextToSpeech.LANG_MISSING_DATA || resDz == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine?.setLanguage(arGeneric) ?: TextToSpeech.LANG_NOT_SUPPORTED
                    } else {
                        resDz
                    }

                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        isReady = false
                        _state.value = VoicePlaybackState.UNAVAILABLE
                    } else {
                        isReady = true
                        engine?.setSpeechRate(0.95f)
                        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                _state.value = VoicePlaybackState.SPEAKING
                            }

                            override fun onDone(utteranceId: String?) {
                                _state.value = VoicePlaybackState.IDLE
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _state.value = VoicePlaybackState.IDLE
                            }
                        })
                    }
                } else {
                    isReady = false
                    _state.value = VoicePlaybackState.UNAVAILABLE
                }
            }
        } catch (_: Throwable) {
            isReady = false
            _state.value = VoicePlaybackState.UNAVAILABLE
        }
    }

    fun speak(text: String, enabledInSettings: Boolean = true) {
        if (!enabledInSettings || text.isBlank()) return
        lastSpokenText = text
        if (!isReady) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "autoquiz_tts_${System.currentTimeMillis()}")
            _state.value = VoicePlaybackState.SPEAKING
        } catch (_: Throwable) {
            _state.value = VoicePlaybackState.IDLE
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        if (_state.value != VoicePlaybackState.UNAVAILABLE) {
            _state.value = VoicePlaybackState.IDLE
        }
    }

    fun replay(enabledInSettings: Boolean = true) {
        if (lastSpokenText.isNotBlank()) {
            speak(lastSpokenText, enabledInSettings)
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
    }
}
