package com.galleryguide.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(voice: Voice, practiceDone: Boolean, onStartPractice: () -> Unit, onReal: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            "갤러리 길잡이",
            Modifier.fillMaxWidth().padding(top = 24.dp),
            color = Navy, fontSize = 36.sp, lineHeight = 46.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Text(
            "사진을 골라\n앨범에 모아 봐요.",
            Modifier.fillMaxWidth(),
            color = Ink, fontSize = 24.sp, lineHeight = 34.sp, textAlign = TextAlign.Center,
        )
        BigButton(
            "1. 연습하기\n(사진 골라 앨범에 넣기)",
            onStartPractice,
            Modifier.fillMaxWidth().heightIn(min = 120.dp),
            fontSize = 28,
        )
        BigButton(
            if (practiceDone) "2. 실제로 해보기\n(삼성 갤러리)" else "2. 실제로 해보기\n(연습을 먼저 해 주세요)",
            onReal,
            Modifier.fillMaxWidth().heightIn(min = 100.dp),
            enabled = practiceDone,
            fontSize = 24,
        )
        VoiceButton(voice, Modifier.fillMaxWidth())
        if (voice.unavailable) VoiceNotice()
        Text(
            "연습은 예시 그림으로 해요.\n내 사진은 그대로예요.",
            Modifier.fillMaxWidth(),
            color = Ink, fontSize = 20.sp, lineHeight = 30.sp, textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun VoiceButton(voice: Voice, modifier: Modifier = Modifier, onTurnedOn: () -> Unit = {}) {
    BigButton(
        if (voice.enabled) "음성 안내 켜짐" else "음성 안내 꺼짐",
        {
            voice.toggle()
            if (voice.enabled) onTurnedOn()
        },
        modifier,
        color = if (voice.enabled) Color(0xFF1B6E3A) else Color(0xFF555555),
        fontSize = 20,
    )
}

@Composable
fun VoiceNotice() {
    Text(
        "이 휴대폰에서는 한국어 음성을 사용할 수 없어요. 글을 보고 따라 해 주세요.",
        color = Orange, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold,
    )
}
