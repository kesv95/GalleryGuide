package com.galleryguide.app

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** 휴대폰에 들어 있는 음성 기능(TTS)으로 안내를 읽어 줍니다. 켜기/끄기 설정은 저장됩니다. */
class Voice(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var enabled by mutableStateOf(prefs.getBoolean("voice", true))
        private set

    /** 한국어 음성을 사용할 수 없으면 true */
    var unavailable by mutableStateOf(false)
        private set

    private var ready = false
    private var pending: String? = null
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            if (status == TextToSpeech.SUCCESS && engine != null &&
                engine.setLanguage(Locale.KOREAN) >= TextToSpeech.LANG_AVAILABLE
            ) {
                engine.setSpeechRate(0.9f)
                ready = true
                pending?.let(::speak)
            } else {
                unavailable = true
            }
            pending = null
        }
    }

    /** 다른 화면(실제로 해보기 설명창)에서 바꾼 설정을 다시 읽습니다. */
    fun reload() {
        enabled = prefs.getBoolean("voice", true)
    }

    fun toggle() {
        enabled = !enabled
        prefs.edit().putBoolean("voice", enabled).apply()
        if (!enabled) stop()
    }

    fun speak(text: String) {
        if (!enabled) return
        if (!ready) {
            pending = text
            return
        }
        // 화면용 줄바꿈과 기호는 읽기 좋게 바꿉니다.
        val spoken = text.replace("\n", " ").replace("(＋)", "").replace("(…)", "")
        tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "guide")
    }

    fun stop() {
        pending = null
        tts?.stop()
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
    }
}
