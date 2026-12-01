package com.galleryguide.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

const val SPEECH_UNSUPPORTED =
    "이 휴대폰은\n말로 정하기가 안 돼요.\n그림을 눌러 주세요."
const val SPEECH_NO_KOREAN =
    "한국어 음성인식\n파일이 필요해요.\n그림을 눌러 주세요."
const val SPEECH_NOT_HEARD = "잘 듣지 못했어요.\n마이크를 누르고\n다시 말해 주세요."
const val SPEECH_NO_PERMISSION =
    "마이크를 허용해야\n말로 정할 수 있어요.\n그림을 눌러도 돼요."
const val SPEECH_FAILED = "잘 안 됐어요.\n다시 해 보거나\n그림을 눌러 주세요."

/**
 * 휴대폰 안에서만 처리하는 음성인식(Android 12 이상).
 * 인터넷을 사용하는 음성인식은 일부러 사용하지 않습니다.
 */
class SpeechInput(
    private val context: Context,
    private val onName: (String) -> Unit,
    private val onProblem: (String) -> Unit,
) {
    var listening by mutableStateOf(false)
        private set

    private var recognizer: SpeechRecognizer? = null

    val available: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    fun start() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !available) {
            onProblem(SPEECH_UNSUPPORTED)
            return
        }
        release()
        val created = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        recognizer = created
        created.setRecognitionListener(listener(created))
        listening = true
        created.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true),
        )
    }

    /** 듣기를 중단하고 마이크를 놓아줍니다. */
    fun release() {
        listening = false
        val old = recognizer ?: return
        recognizer = null
        old.cancel()
        old.destroy()
    }

    private fun listener(owner: SpeechRecognizer) = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            // 이미 중단한 인식의 늦은 결과는 무시합니다.
            if (recognizer !== owner) return
            val name = spokenAlbumName(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION))
            release()
            if (name != null) onName(name) else onProblem(SPEECH_NOT_HEARD)
        }

        override fun onError(error: Int) {
            if (recognizer !== owner) return
            release()
            onProblem(messageFor(error))
        }

        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onPartialResults(partialResults: Bundle?) = Unit
        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun messageFor(error: Int) = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SPEECH_NOT_HEARD
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SPEECH_NO_PERMISSION
        // 12: 지원하지 않는 언어, 13: 언어 파일 없음 (Android 12 이상에서 사용하는 값)
        12, 13 -> SPEECH_NO_KOREAN
        else -> SPEECH_FAILED
    }
}
