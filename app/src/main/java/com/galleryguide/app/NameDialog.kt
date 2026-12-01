package com.galleryguide.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** 눌러서 바로 정할 수 있는 이름 (그림, 이름) */
private val nameKeywords = listOf(
    "👪" to "가족", "🧳" to "여행", "🌸" to "꽃",
    "🐶" to "강아지", "🎂" to "생일", "🍲" to "음식",
    "🌊" to "바다", "⛰️" to "산", "🍁" to "단풍",
)

/** 새 앨범의 이름을 말, 그림 단추, 글자 중 하나로 정하는 화면 */
@Composable
fun NameDialog(state: PracticeState, voice: Voice, actions: PracticeActions) {
    val focus = LocalFocusManager.current
    val hasName = state.albumName.isNotBlank()
    val speech = rememberSpeechInput(voice, actions)

    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("새 앨범", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = state.albumName,
                onValueChange = { name ->
                    speech.cancel()
                    actions.update { it.typeName(name) }
                },
                modifier = Modifier.fillMaxWidth().highlight(!hasName),
                placeholder = { Text("앨범 이름", fontSize = 24.sp) },
                textStyle = TextStyle(fontSize = 26.sp, color = Ink),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            )
            BigButton(
                if (speech.listening) "👂 듣고 있어요…\n(그만 들으려면 누르기)" else "🎤 말로 이름 정하기",
                {
                    focus.clearFocus()
                    if (speech.listening) speech.cancel() else speech.request()
                },
                Modifier.fillMaxWidth(),
                color = if (speech.listening) Color(0xFFB3261E) else Color(0xFF1B6E3A),
                fontSize = 22,
            )
            speech.status?.let {
                Text(it, color = Ink, fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
            }
            Text("아래 그림을 눌러도 돼요.", color = Ink, fontSize = 18.sp)
            nameKeywords.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (picture, name) ->
                        BigButton(
                            "$picture\n$name",
                            {
                                focus.clearFocus()
                                speech.cancel()
                                actions.update { it.typeName(name) }
                            },
                            Modifier.weight(1f), color = Color(0xFF44617F), fontSize = 20,
                        )
                    }
                }
            }
        }
        // '추가' 단추는 스크롤하지 않아도 항상 보이도록 아래에 고정합니다.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton("취소", { actions.update { it.wrongTap() } }, Modifier.weight(1f), color = Color(0xFF666666))
            BigButton(
                "추가",
                {
                    focus.clearFocus()
                    speech.cancel()
                    actions.update { it.confirmName() }
                },
                Modifier.weight(1f).highlight(hasName),
            )
        }
    }
}

/** 음성인식의 권한 요청, 상태 문구, 화면을 벗어날 때의 정리를 담당합니다. */
private class SpeechControl(
    private val input: () -> SpeechInput,
    private val statusText: () -> String?,
    val request: () -> Unit,
    val cancel: () -> Unit,
) {
    val listening: Boolean get() = input().listening
    val status: String? get() = statusText()
}

@Composable
private fun rememberSpeechInput(voice: Voice, actions: PracticeActions): SpeechControl {
    val context = LocalContext.current
    val update by rememberUpdatedState(actions.update)
    var status by remember { mutableStateOf<String?>(null) }

    val input = remember {
        fun report(text: String) {
            status = text
            voice.speak(text)
        }
        SpeechInput(
            context,
            onName = { name ->
                update { it.typeName(name) }
                report("'$name'(으)로 들었어요.\n맞으면 '추가'를 눌러 주세요.")
            },
            onProblem = ::report,
        )
    }

    fun listen() {
        // 안내 음성이 마이크에 들어가지 않도록 먼저 멈춥니다.
        voice.stop()
        status = null
        input.start()
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            listen()
        } else {
            status = SPEECH_NO_PERMISSION
            voice.speak(SPEECH_NO_PERMISSION)
        }
    }

    // 앱을 벗어나거나 다음 단계로 넘어가면 마이크를 끕니다.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) input.release()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            input.release()
        }
    }

    return SpeechControl(
        input = { input },
        statusText = { status },
        request = {
            val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            when {
                // 사용할 수 없는 휴대폰에서는 마이크 권한을 묻지 않습니다.
                !input.available -> input.start()
                granted -> listen()
                else -> permission.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        cancel = {
            status = null
            input.release()
        },
    )
}
