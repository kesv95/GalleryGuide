package com.galleryguide.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 연습용 예시 사진. 실제 사진 대신 그림 문자를 사용합니다. */
private data class SamplePhoto(val id: Int, val picture: String, val label: String, val color: Color)

private val samplePhotos = listOf(
    SamplePhoto(0, "🌸", "꽃", Color(0xFFFFD6E0)),
    SamplePhoto(1, "🐶", "강아지", Color(0xFFFFE8B3)),
    SamplePhoto(2, "🏔️", "산", Color(0xFFCDE7FF)),
    SamplePhoto(3, "🍲", "음식", Color(0xFFFFD9C2)),
    SamplePhoto(4, "🌊", "바다", Color(0xFFC7F0EC)),
    SamplePhoto(5, "🍁", "단풍", Color(0xFFF6D0B1)),
    SamplePhoto(6, "🎂", "생일", Color(0xFFE6D7FF)),
    SamplePhoto(7, "🐱", "고양이", Color(0xFFE3E3E3)),
    SamplePhoto(8, "🌳", "나무", Color(0xFFD4EDC4)),
)

/** '있는 앨범에 넣기' 연습에 보이는 앨범 */
private val existingAlbums: List<Pair<String, SamplePhoto?>> by lazy {
    listOf("가족" to samplePhotos[6], "여행" to samplePhotos[4], "꽃" to samplePhotos[0])
}

/** 연습 화면에서 누를 수 있는 동작 */
class PracticeActions(
    val update: ((PracticeState) -> PracticeState) -> Unit,
    val back: () -> Unit,
    val exit: () -> Unit,
    val restart: () -> Unit,
    val repeatVoice: () -> Unit,
    val tryForReal: () -> Unit,
)

@Composable
fun PracticeScreen(state: PracticeState, voice: Voice, actions: PracticeActions) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // 글자를 아주 크게 설정해도 연습 화면이 보이도록 안내 영역의 높이를 제한합니다.
        val guideMaxHeight = maxHeight * 0.45f
        Column(Modifier.fillMaxSize()) {
            GuidePanel(state, voice, actions, Modifier.heightIn(max = guideMaxHeight))
            if (state.step == Step.DONE) {
                ResultArea(state, actions, Modifier.weight(1f))
            } else {
                MockGallery(state, voice, actions, Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuidePanel(state: PracticeState, voice: Voice, actions: PracticeActions, modifier: Modifier) {
    // 키보드가 올라오면 입력창과 '추가' 단추가 보이도록 안내 문장만 남깁니다.
    val typing = WindowInsets.isImeVisible
    Column(
        modifier.fillMaxWidth().background(Cream).verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!typing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.step != Step.DONE) {
                    BigButton("◀ 이전", actions.back, Modifier.weight(1f), fontSize = 18)
                }
                BigButton("그만하기", actions.exit, Modifier.weight(1f), fontSize = 18)
            }
            Text(
                if (state.step == Step.DONE) {
                    "연습 끝"
                } else {
                    "연습 ${state.steps.indexOf(state.step) + 1} / ${state.steps.size - 1}"
                },
                color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            )
        }
        Text(
            state.message,
            color = if (state.hint == null) Ink else Orange,
            fontSize = 24.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold,
        )
        if (!typing) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceButton(voice, Modifier.weight(1f), onTurnedOn = actions.repeatVoice)
                BigButton(
                    "다시 듣기", actions.repeatVoice, Modifier.weight(1f),
                    enabled = voice.enabled && !voice.unavailable, fontSize = 20,
                )
            }
            if (voice.unavailable) VoiceNotice()
        }
    }
}

/** 삼성 갤러리를 본뜬 연습용 화면 */
@Composable
private fun MockGallery(state: PracticeState, voice: Voice, actions: PracticeActions, modifier: Modifier) {
    val frame = RoundedCornerShape(18.dp)
    val spots = remember { Spots() }
    Box(
        modifier.fillMaxWidth().padding(8.dp).clip(frame).background(Color.White).border(3.dp, Navy, frame)
            .plainClick { actions.update { it.wrongTap() } },
    ) {
        CompositionLocalProvider(LocalSpots provides spots) {
          when (state.step) {
            Step.OPEN_ALBUM_TAB -> PhotosPage(state, actions)
            Step.PRESS_PLUS, Step.CHOOSE_ALBUM, Step.OPEN_PHOTO_TAB -> AlbumListPage(state, actions)
            Step.ENTER_NAME -> NameDialog(state, voice, actions)
            Step.PICK_AND_DONE -> PickerPage(state, actions)
            Step.CONFIRM_TRANSFER -> ConfirmDialog(state, actions)
            Step.SELECT_PHOTOS -> SelectPage(state, actions)
            Step.CHOOSE_TRANSFER -> CopyOrMoveSheet(state, actions)
            Step.CHOOSE_TARGET -> TargetPage(state, actions)
            Step.DONE -> Unit
          }
        }
        SpotlightLayer(spots, Modifier.matchParentSize())
    }
}

@Composable
private fun ColumnScope.PhotoGrid(
    selected: Set<Int>,
    highlight: Boolean,
    onClick: (Int) -> Unit,
    onLongClick: ((Int) -> Unit)? = null,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.weight(1f).fillMaxWidth().padding(4.dp).highlight(highlight).padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(samplePhotos, key = { it.id }) { photo ->
            PhotoTile(
                photo, photo.id in selected,
                onClick = { onClick(photo.id) },
                onLongClick = onLongClick?.let { handler -> { handler(photo.id) } },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoTile(
    photo: SamplePhoto,
    selected: Boolean,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val description = if (selected) "${photo.label} 사진, 선택됨" else "${photo.label} 사진"
    Box(
        Modifier.aspectRatio(1f).background(photo.color)
            .then(
                if (onClick != null) {
                    Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(photo.picture, fontSize = 40.sp)
        if (selected) {
            Box(Modifier.fillMaxSize().border(5.dp, Navy), contentAlignment = Alignment.TopEnd) {
                Text(
                    " ✔ ", Modifier.background(Navy), color = Color.White,
                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun TitleBar(title: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title, Modifier.weight(1f), color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        trailing()
    }
}

@Composable
private fun BottomTabs(
    albumSelected: Boolean,
    onPhoto: () -> Unit,
    onAlbum: () -> Unit,
    redPhoto: Boolean = false,
    highlightAlbum: Boolean = false,
) {
    Row(Modifier.fillMaxWidth().background(Color(0xFFF1F1F1)).padding(6.dp)) {
        TabItem("사진", !albumSelected, Modifier.weight(1f).spot(redPhoto), onPhoto)
        TabItem("앨범", albumSelected, Modifier.weight(1f).spot(highlightAlbum), onAlbum)
    }
}

@Composable
private fun TabItem(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min = 56.dp).clickable(onClick = onClick).padding(8.dp), contentAlignment = Alignment.Center) {
        Text(
            text, color = if (selected) Ink else Color(0xFF666666), fontSize = 22.sp,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun PhotosPage(state: PracticeState, actions: PracticeActions) {
    Column(Modifier.fillMaxSize()) {
        TitleBar("갤러리")
        PhotoGrid(emptySet(), highlight = false, onClick = { actions.update { it.wrongTap() } })
        BottomTabs(
            albumSelected = false,
            onPhoto = { actions.update { it.wrongTap() } },
            onAlbum = { actions.update { it.openAlbumTab() } },
            highlightAlbum = state.step == Step.OPEN_ALBUM_TAB,
        )
    }
}

/** 앨범 화면. 앨범을 만든 뒤에는 새 앨범이 맨 앞에 보입니다. */
@Composable
private fun AlbumListPage(state: PracticeState, actions: PracticeActions) {
    val created = state.step == Step.OPEN_PHOTO_TAB
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                Column(Modifier.fillMaxSize()) {
                    TitleBar("앨범") {
                        MenuText("＋", "만들기", state.step == Step.PRESS_PLUS, 34) {
                            actions.update { it.pressPlus() }
                        }
                    }
                    Row(
                        Modifier.weight(1f).fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val wrong = { actions.update { it.wrongTap() } }
                        if (created) AlbumCard(state.albumName, null, Modifier.weight(1f), wrong)
                        AlbumCard("카메라", samplePhotos[2], Modifier.weight(1f), wrong)
                        AlbumCard("스크린샷", samplePhotos[8], Modifier.weight(1f), wrong)
                    }
                }
            }
            BottomTabs(
                albumSelected = true,
                onPhoto = { actions.update { it.openPhotoTab() } },
                onAlbum = { actions.update { it.wrongTap() } },
                redPhoto = created,
            )
        }
        if (state.step == Step.CHOOSE_ALBUM) CreateChooser(actions)
    }
}

/** '만들 항목 선택' 창. 창 밖은 어둡게 하고 '앨범'에 빨간 테두리를 두릅니다. */
@Composable
private fun BoxScope.CreateChooser(actions: PracticeActions) {
    Scrim { actions.update { it.wrongTap() } }
    Column(
        Modifier.align(Alignment.Center).fillMaxWidth().padding(20.dp)
            .background(Color.White, RoundedCornerShape(18.dp)).plainClick { }
            .verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("만들 항목 선택", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        MenuText(
            "앨범", "앨범 만들기 항목", false, 28,
            Modifier.fillMaxWidth().spot(true),
        ) { actions.update { it.chooseAlbum() } }
        MenuText("그룹", "그룹", false, 28, Modifier.fillMaxWidth()) { actions.update { it.wrongTap() } }
    }
}

@Composable
private fun MenuText(
    text: String,
    description: String,
    highlighted: Boolean,
    size: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.heightIn(min = 56.dp).widthIn(min = 56.dp).spot(highlighted).clickable(onClick = onClick)
            .semantics { contentDescription = description }.padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Ink, fontSize = size.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AlbumCard(name: String, cover: SamplePhoto?, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                .background(cover?.color ?: Color(0xFFEEEEEE)),
            contentAlignment = Alignment.Center,
        ) { Text(cover?.picture ?: "새 앨범", fontSize = if (cover != null) 40.sp else 18.sp, color = Ink) }
        Text(name, color = Ink, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 창 밖이나 지금 쓰지 않는 곳을 어둡게 덮습니다. */
@Composable
private fun BoxScope.Scrim(onClick: () -> Unit) {
    Box(Modifier.matchParentSize().background(Color(0x99000000)).plainClick(onClick))
}

/** 새 앨범에 넣을 사진을 누른 뒤, 오른쪽 위의 '완료'를 누릅니다. */
@Composable
private fun PickerPage(state: PracticeState, actions: PracticeActions) {
    val hasPhoto = state.selected.isNotEmpty()
    Column(Modifier.fillMaxSize()) {
        TitleBar(if (hasPhoto) "${state.selected.size}개 선택" else "항목 선택") {
            MenuText(
                "완료", "완료", false, 26,
                Modifier.spot(hasPhoto),
            ) { actions.update { it.pressDone() } }
        }
        PhotoGrid(
            state.selected,
            highlight = !hasPhoto,
            onClick = { id -> actions.update { it.pickPhoto(id) } },
        )
        BottomTabs(
            albumSelected = false,
            onPhoto = { actions.update { it.wrongTap() } },
            onAlbum = { actions.update { it.wrongTap() } },
        )
    }
}

/** "이미지 n개를 복사하거나 이동할까요?" 창 */
@Composable
private fun BoxScope.ConfirmDialog(state: PracticeState, actions: PracticeActions) {
    Scrim { actions.update { it.wrongTap() } }
    Column(
        Modifier.align(Alignment.Center).fillMaxWidth().padding(16.dp)
            .background(Color.White, RoundedCornerShape(18.dp)).plainClick { }
            .verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "이미지 ${state.selected.size}개를\n복사하거나 이동할까요?",
            color = Ink, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MenuText("취소", "취소", false, 22, Modifier.weight(1f)) { actions.update { it.wrongTap() } }
            Transfer.entries.forEach { choice ->
                val name = if (choice == Transfer.COPY) "복사" else "이동"
                MenuText(
                    name, name, false, 22,
                    Modifier.weight(1f).spot(true),
                ) { actions.update { it.confirmTransfer(choice) } }
            }
        }
    }
}

/** 사진을 길게 눌러 고른 뒤, 아래의 '더보기'를 누릅니다. */
@Composable
private fun SelectPage(state: PracticeState, actions: PracticeActions) {
    val hasPhoto = state.selected.isNotEmpty()
    Column(Modifier.fillMaxSize()) {
        TitleBar(if (hasPhoto) "${state.selected.size}개 선택" else "사진")
        PhotoGrid(
            state.selected,
            highlight = !hasPhoto,
            onClick = { id -> actions.update { it.tapPhoto(id) } },
            onLongClick = { id -> actions.update { it.longPressPhoto(id) } },
        )
        if (hasPhoto) {
            Row(Modifier.fillMaxWidth().background(Color(0xFFF1F1F1)).padding(6.dp)) {
                TabItem("공유", false, Modifier.weight(1f)) { actions.update { it.wrongTap() } }
                TabItem("삭제", false, Modifier.weight(1f)) { actions.update { it.wrongTap() } }
                TabItem("…\n더보기", true, Modifier.weight(1f).spot(true)) { actions.update { it.pressMore() } }
            }
        } else {
            BottomTabs(
                albumSelected = false,
                onPhoto = { actions.update { it.wrongTap() } },
                onAlbum = { actions.update { it.wrongTap() } },
            )
        }
    }
}

@Composable
private fun BoxScope.CopyOrMoveSheet(state: PracticeState, actions: PracticeActions) {
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "사진 ${state.selected.size}장을 어떻게 넣을까요?",
            color = Ink, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold,
        )
        // 복사와 이동 중 어느 것을 골라도 됩니다.
        Transfer.entries.forEach { choice ->
            BigButton(
                "${choice.label}\n(${choice.explanation})",
                { actions.update { it.chooseTransfer(choice) } },
                Modifier.fillMaxWidth().spot(true), fontSize = 22,
            )
        }
    }
}

/** 사진을 넣을 앨범을 고르는 화면 */
@Composable
private fun TargetPage(state: PracticeState, actions: PracticeActions) {
    Column(Modifier.fillMaxSize()) {
        TitleBar("앨범 선택")
        Row(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            existingAlbums.forEach { (name, cover) ->
                Box(Modifier.weight(1f).spot(true).padding(6.dp)) {
                    AlbumCard(name, cover, Modifier) { actions.update { it.chooseTarget(name) } }
                }
            }
        }
    }
}

@Composable
private fun ResultArea(state: PracticeState, actions: PracticeActions, modifier: Modifier) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "'${state.albumName}' 앨범 · 사진 ${state.selected.size}장",
            color = Ink, fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        state.transfer?.let {
            Text(it.result, color = Navy, fontSize = 22.sp, lineHeight = 31.sp, textAlign = TextAlign.Center)
        }
        samplePhotos.filter { it.id in state.selected }.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { photo -> Box(Modifier.weight(1f)) { PhotoTile(photo, selected = false) } }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
        Text("다음에 무엇을 할까요?", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        BigButton("실제로 해보기", actions.tryForReal, Modifier.fillMaxWidth(), color = Color(0xFF1B6E3A), fontSize = 26)
        BigButton("다시 연습하기", actions.restart, Modifier.fillMaxWidth(), fontSize = 24)
        BigButton("처음 화면으로", actions.exit, Modifier.fillMaxWidth(), color = Color(0xFF666666), fontSize = 24)
    }
}

/** 눌림 효과 없이 터치만 받습니다. (빈 곳을 눌렀을 때 도움말 표시) */
@Composable
private fun Modifier.plainClick(onClick: () -> Unit): Modifier =
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
