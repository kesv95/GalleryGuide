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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 어디에서 갈래를 묻는지 */
enum class Purpose(val title: String, val question: String) {
    PRACTICE("연습하기", "어떤 것을 연습할까요?"),
    REAL("실제로 해보기", "어떻게 하고 싶으세요?"),
}

/** '새 앨범 만들기'와 '있는 앨범에 넣기' 중 하나를 고르는 화면 */
@Composable
fun RouteScreen(purpose: Purpose, voice: Voice, onChoose: (Route) -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        BigButton("◀ 처음 화면", onBack, color = Color(0xFF666666), fontSize = 20)
        Text(purpose.title, color = Navy, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            purpose.question,
            color = Ink, fontSize = 30.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold,
        )
        BigButton(
            "📁 ${Route.NEW_ALBUM.label}\n(앨범을 만들고 사진 넣기)",
            { onChoose(Route.NEW_ALBUM) },
            Modifier.fillMaxWidth().heightIn(min = 130.dp), fontSize = 24,
        )
        BigButton(
            "🖼️ ${Route.EXISTING_ALBUM.label}\n(이미 만든 앨범에 사진 넣기)",
            { onChoose(Route.EXISTING_ALBUM) },
            Modifier.fillMaxWidth().heightIn(min = 130.dp), color = Color(0xFF1B6E3A), fontSize = 24,
        )
        VoiceButton(voice, Modifier.fillMaxWidth(), onTurnedOn = { voice.speak(purpose.question) })
    }
}
