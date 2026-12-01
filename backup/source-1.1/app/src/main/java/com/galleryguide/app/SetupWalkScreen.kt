package com.galleryguide.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 설정 화면을 본뜬 그림에서 누를 곳을 하나씩 따라 해 봅니다. */
@Composable
fun SetupWalkScreen(walk: SetupState, triedSettings: Boolean, voice: Voice, actions: SetupActions) {
    // 단계가 바뀌거나 잘못 눌렀을 때 안내를 읽어 줍니다.
    LaunchedEffect(walk.path, walk.index, walk.hintCount) { voice.speak(walk.message) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val guideMaxHeight = maxHeight * 0.48f
        Column(Modifier.fillMaxSize()) {
            WalkPanel(walk, voice, actions, Modifier.heightIn(max = guideMaxHeight))
            if (walk.step == null) {
                SetupSummary(walk, triedSettings, actions, Modifier.weight(1f))
            } else {
                MockSettings(walk, actions, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WalkPanel(walk: SetupState, voice: Voice, actions: SetupActions, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().background(Cream).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BigButton("◀ 이전", { actions.setWalk(walk.back()) }, Modifier.weight(1f), fontSize = 18)
            BigButton("그만하기", { actions.setWalk(null) }, Modifier.weight(1f), fontSize = 18)
        }
        if (walk.step != null) {
            // 진짜 설정으로 착각하지 않도록 계속 알려 줍니다.
            Text(
                "연습 그림 ${walk.index + 1} / ${walk.path.steps.size}\n진짜 설정은 그대로예요",
                color = Red, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold,
            )
        }
        Text(
            walk.message,
            color = if (walk.hint == null) Ink else Orange,
            fontSize = 24.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceButton(voice, Modifier.weight(1f), onTurnedOn = { voice.speak(walk.message) })
            BigButton(
                "다시 듣기", { voice.speak(walk.message) }, Modifier.weight(1f),
                enabled = voice.enabled && !voice.unavailable, fontSize = 20,
            )
        }
        if (voice.unavailable) VoiceNotice()
    }
}

@Composable
private fun MockSettings(walk: SetupState, actions: SetupActions, modifier: Modifier) {
    val frame = RoundedCornerShape(18.dp)
    val spots = remember { Spots() }
    val tap = { step: SetupStep -> actions.setWalk(walk.tap(step)) }
    val wrong = { actions.setWalk(walk.wrongTap()) }

    Box(
        modifier.fillMaxWidth().padding(8.dp).clip(frame).background(Color(0xFFF4F4F6)).border(3.dp, Navy, frame)
            .quietClick(wrong),
    ) {
        CompositionLocalProvider(LocalSpots provides spots) {
            // 단계마다 화면을 새로 만들어 스크롤 위치가 이어지지 않게 합니다.
            key(walk.step) {
                when (walk.step) {
                    SetupStep.INSTALLED_APPS -> Page("접근성") {
                        listOf("시각 보조", "청각 보조", "입력 및 동작").forEach { Line(it, onClick = wrong) }
                        Line("설치된 앱", spot = true) { tap(SetupStep.INSTALLED_APPS) }
                    }
                    SetupStep.CHOOSE_APP -> Page("설치된 앱") {
                        Line("갤러리 길잡이", "사용 안 함", spot = true) { tap(SetupStep.CHOOSE_APP) }
                    }
                    SetupStep.TURN_ON -> Page("갤러리 길잡이") {
                        Line("사용 안 함", trailing = "○━", spot = true) { tap(SetupStep.TURN_ON) }
                        Line("삼성 갤러리에서 눌러야 할 곳을 알려 줍니다.", onClick = wrong)
                    }
                    SetupStep.ALLOW -> Dialog(
                        "갤러리 길잡이가 기기를\n전체 제어하도록 허용할까요?",
                        "놀라지 마세요. 갤러리에서 누를 곳을 알려 주려고 필요해요.",
                    ) {
                        Choice("거부", Modifier.weight(1f), spot = false, onClick = wrong)
                        Choice("허용", Modifier.weight(1f), spot = true) { tap(SetupStep.ALLOW) }
                    }
                    SetupStep.CLOSE_NOTICE -> Dialog("제한된 설정", "보안을 위해 지금은 이 설정을 사용할 수 없어요.") {
                        Choice("확인", Modifier.weight(1f), spot = true) { tap(SetupStep.CLOSE_NOTICE) }
                    }
                    SetupStep.APP_MENU -> Page(
                        "앱 정보",
                        trailing = {
                            Choice("⋮", Modifier.widthIn(min = 64.dp), spot = true) { tap(SetupStep.APP_MENU) }
                        },
                    ) {
                        Line("갤러리 길잡이", onClick = wrong)
                        Line("알림", onClick = wrong)
                        Line("권한", onClick = wrong)
                    }
                    SetupStep.ALLOW_RESTRICTED -> Page("앱 정보") {
                        Line("제한된 설정 허용", spot = true) { tap(SetupStep.ALLOW_RESTRICTED) }
                    }
                    null -> Unit
                }
            }
        }
        SpotlightLayer(spots, Modifier.matchParentSize())
    }
}

@Composable
private fun Page(title: String, trailing: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
            trailing()
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { content() }
    }
}

@Composable
private fun Line(
    title: String,
    detail: String? = null,
    trailing: String? = null,
    spot: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().spot(spot).background(Color.White, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 22.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold)
            if (detail != null) Text(detail, color = Color(0xFF555555), fontSize = 17.sp)
        }
        if (trailing != null) Text(trailing, color = Color(0xFF555555), fontSize = 26.sp)
    }
}

@Composable
private fun BoxScope.Dialog(title: String, body: String, buttons: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp)
            .background(Color.White, RoundedCornerShape(18.dp)).verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, color = Ink, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
        Text(body, color = Ink, fontSize = 17.sp, lineHeight = 24.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
    }
}

@Composable
private fun Choice(text: String, modifier: Modifier, spot: Boolean, onClick: () -> Unit) {
    Box(
        modifier.spot(spot).background(Color.White, RoundedCornerShape(14.dp)).clickable(onClick = onClick)
            .heightIn(min = 56.dp).padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Modifier.quietClick(onClick: () -> Unit): Modifier =
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
