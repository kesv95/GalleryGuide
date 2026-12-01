package com.galleryguide.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Gray = Color(0xFF666666)

/** 설정 안내 화면에서 할 수 있는 동작 */
class SetupActions(
    val setWalk: (SetupState?) -> Unit,
    val openAccessibility: () -> Unit,
    val openAppInfo: () -> Unit,
    val openGallery: () -> Unit,
    val exit: () -> Unit,
)

/** 지금 눌러야 할 큰 단추를 빨간 테두리로 감쌉니다. */
private fun Modifier.redFrame() = border(5.dp, Red, RoundedCornerShape(18.dp)).padding(8.dp)

/**
 * '실제로 해보기'에 필요한 접근성 설정을 안내합니다. 처음 한 번만 필요합니다.
 * @param walk 설정 그림을 따라 하는 중이면 그 상태, 아니면 null
 * @param triedSettings 진짜 설정을 열어 본 적이 있는지
 */
@Composable
fun SetupScreen(
    enabled: Boolean,
    walk: SetupState?,
    triedSettings: Boolean,
    voice: Voice,
    actions: SetupActions,
) {
    when {
        enabled -> ReadyScreen(voice, actions)
        walk != null -> SetupWalkScreen(walk, triedSettings, voice, actions)
        else -> IntroScreen(triedSettings, voice, actions)
    }
}

@Composable
private fun SetupColumn(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) { content() }
}

@Composable
private fun ReadyScreen(voice: Voice, actions: SetupActions) {
    LaunchedEffect(Unit) { voice.speak(SETUP_DONE_MESSAGE) }
    SetupColumn {
        BigButton("◀ 처음 화면", actions.exit, color = Gray, fontSize = 20)
        Title(SETUP_DONE_MESSAGE)
        Column(Modifier.fillMaxWidth().redFrame()) {
            BigButton("갤러리 열기", actions.openGallery, Modifier.fillMaxWidth(), fontSize = 30)
        }
        PrivacyNotes()
    }
}

@Composable
private fun IntroScreen(triedSettings: Boolean, voice: Voice, actions: SetupActions) {
    val message = if (triedSettings) {
        "아직 켜지지 않았어요.\n다시 따라 해 볼까요?"
    } else {
        "처음 한 번만\n설정이 필요해요."
    }
    LaunchedEffect(message) { voice.speak("$message 빨간 테두리의 단추를 눌러 주세요.") }
    SetupColumn {
        BigButton("◀ 처음 화면", actions.exit, color = Gray, fontSize = 20)
        Title(message)
        Body("빨간 테두리의 단추를 누르면, 어디를 눌러야 하는지 그림으로 먼저 알려 드려요.")
        Column(Modifier.fillMaxWidth().redFrame()) {
            BigButton(
                "설정 방법 따라 해보기",
                { actions.setWalk(SetupState(SetupPath.ENABLE)) },
                Modifier.fillMaxWidth(), fontSize = 26,
            )
        }
        BigButton(
            "'제한된 설정'이라고 나와서\n안 켜질 때",
            { actions.setWalk(SetupState(SetupPath.RESTRICTED)) },
            Modifier.fillMaxWidth(), color = Color(0xFF44617F), fontSize = 21,
        )
        BigButton("방법을 알아요. 설정 열기", actions.openAccessibility, Modifier.fillMaxWidth(), color = Gray, fontSize = 19)
        VoiceButton(voice, Modifier.fillMaxWidth())
        Body("어려우면 가족이나 도와주는 분께 부탁해 주세요.")
        PrivacyNotes()
    }
}

/** 그림을 다 따라 한 뒤, 진짜 설정을 여는 화면 */
@Composable
fun SetupSummary(walk: SetupState, triedSettings: Boolean, actions: SetupActions, modifier: Modifier = Modifier) {
    val restricted = walk.path == SetupPath.RESTRICTED
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 설정을 열었다가 켜지 못하고 돌아온 경우를 알려 줍니다.
        if (triedSettings && !restricted) {
            Text(
                "아직 켜지지 않았어요. 한 번 더 해 보세요.",
                color = Red, fontSize = 22.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold,
            )
        }
        Column(
            Modifier.fillMaxWidth().background(Cream, RoundedCornerShape(14.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("진짜 설정에서 누를 순서", color = Navy, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            walk.path.summary.forEachIndexed { index, line ->
                Text(
                    "${index + 1}. $line",
                    color = Ink, fontSize = 22.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
        Column(Modifier.fillMaxWidth().redFrame()) {
            BigButton(
                if (restricted) "진짜 앱 정보 열기" else "진짜 설정 열기",
                if (restricted) actions.openAppInfo else actions.openAccessibility,
                Modifier.fillMaxWidth(), fontSize = 26,
            )
        }
        Body("다 누른 다음에는 휴대폰의 뒤로 가기를 눌러 이 앱으로 돌아와 주세요.")
        if (restricted) {
            // 제한을 푼 뒤에는 접근성 설정을 다시 켜야 합니다.
            BigButton(
                "다음: 접근성 설정 따라 하기",
                { actions.setWalk(SetupState(SetupPath.ENABLE)) },
                Modifier.fillMaxWidth(), color = Color(0xFF1B6E3A), fontSize = 22,
            )
        } else {
            BigButton(
                "'제한된 설정'이 나왔어요",
                { actions.setWalk(SetupState(SetupPath.RESTRICTED)) },
                Modifier.fillMaxWidth(), color = Color(0xFF44617F), fontSize = 21,
            )
        }
        BigButton(
            "그림으로 다시 보기",
            { actions.setWalk(SetupState(walk.path)) },
            Modifier.fillMaxWidth(), color = Gray, fontSize = 20,
        )
    }
}

@Composable
private fun PrivacyNotes() {
    Column(
        Modifier.fillMaxWidth().background(Cream, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Body("• '실제로 해보기'에서는 내 진짜 사진과 앨범이 바뀌어요.")
        Body("• 안내하는 동안에만 갤러리 화면의 글자와 누른 탭을 확인해 누를 곳을 찾아요.")
        Body("• 읽은 내용은 저장하거나 보내지 않고, 대신 누르지도 않아요.")
    }
}

@Composable
private fun Title(text: String) {
    Text(text, color = Navy, fontSize = 30.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Body(text: String) {
    Text(text, color = Ink, fontSize = 19.sp, lineHeight = 28.sp)
}
