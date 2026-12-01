package com.galleryguide.app

/*
 * '실제로 해보기'에서 지금 삼성 갤러리 화면이 어느 단계인지 판단합니다.
 * 갤러리의 메뉴 이름이 다르면 아래 이름 목록을 고치면 됩니다.
 *
 * 새 앨범: 앨범 탭 → ＋ → 만들 항목에서 '앨범' → 이름 → 사진 탭 → 사진 누르기
 *          → 오른쪽 위 '완료' → "복사하거나 이동할까요?" 창에서 복사/이동
 * 있는 앨범: 사진 탭 → 사진 길게 누르기 → 아래 '더보기' → '앨범으로 복사/이동' → 앨범 고르기
 */

/** 앨범 화면의 '＋' 단추 이름 후보. 앞에 있을수록 먼저 찾습니다. */
private val plusLabels =
    listOf("＋", "+", "앨범 만들기", "앨범 추가", "새로 만들기", "만들기", "추가", "Create", "Add")

/** '만들 항목 선택' 창에 '앨범'과 함께 나오는 다른 항목 */
private val chooserSiblings = listOf("그룹", "자동 업데이트 앨범", "자동 업데이트되는 앨범", "공유 앨범", "폴더")

/** 사진을 고른 뒤 아래에 나오는 '더보기' 단추 이름 후보 */
private val moreLabels = listOf("더보기", "더 보기", "옵션 더보기", "추가 옵션", "More options", "More", "⋮", "…")

private val copyLabels = listOf("앨범으로 복사", "앨범에 복사", "앨범으로 복사하기")
private val moveLabels = listOf("앨범으로 이동", "앨범으로 옮기기", "앨범으로 이동하기")

/** 앨범 목록에 흔히 보이는 이름. 두 가지 이상 보이면 앨범 화면으로 봅니다. */
private val commonAlbumNames =
    listOf("카메라", "스크린샷", "스크린 샷", "다운로드", "카카오톡", "Camera", "Screenshots", "Download", "KakaoTalk")

/** 이름 입력 창에 있는 확인 단추의 이름 후보 */
private val confirmLabels = listOf("추가", "만들기", "생성", "확인", "완료")

/** '완료', '완료 (2)', '완료 버튼'처럼 쓰인 완료 단추의 글자 */
private val doneLabel = Regex("""완료(\s*\(?\d+\)?)?(,?\s*버튼)?""")

/** "2개 선택", "1장 선택됨" 처럼 고른 개수를 알려 주는 글자 */
private val selectionCount = Regex("""(\d+)\s*(개|장)?\s*(항목\s*)?(선택됨|선택함|선택)""")

data class Area(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2

    fun union(other: Area) =
        Area(minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom))

    fun expand(by: Int) = Area(left - by, top - by, right + by, bottom + by)

    companion object {
        /** 위치를 알 수 없을 때 */
        val UNKNOWN = Area(0, 0, 0, 0)
    }
}

/** 화면에 보이는 요소 하나. 판단에 필요한 정보만 담습니다. */
data class ScreenItem(
    val text: String = "",
    val description: String = "",
    val area: Area = Area(0, 0, 0, 0),
    val selected: Boolean = false,
    val editable: Boolean = false,
) {
    val labels: List<String> get() = listOf(text.trim(), description.trim()).filter { it.isNotEmpty() }

    /** 선택 표시가 없는 휴대폰은 "사진, 선택됨"처럼 설명 글로만 알려 주기도 합니다. */
    val isOn: Boolean get() = selected || labels.any { "선택됨" in it && ("탭" in it || "," in it) }
}

/**
 * 누를 단추를 알려 주는 단계는 [GuideResult.targets]를 채웁니다.
 * targets가 있으면 그 단추에 빨간 테두리를 두르고 나머지는 까맣게 덮습니다.
 * 이름을 따로 적는 규칙이므로 단계마다 색이나 어둡기를 정하지 않습니다.
 *
 * @param arrow 화살표도 그릴지
 * @param picking 사진을 고르는 동안이라 설명창을 작게 할지
 */
enum class GuideStage(
    val message: String,
    val arrow: Boolean = false,
    val picking: Boolean = false,
) {
    FIND_PLUS("'앨범' 화면에서\n더하기(＋) 단추를\n찾아 눌러 주세요."),
    ALBUM_TAB("먼저 '앨범'을\n눌러 주세요.", arrow = true),
    PLUS("더하기(＋)를 눌러 주세요.\n새 앨범을 만들어요.", arrow = true),
    CHOOSER("빨간 테두리의\n'앨범'을 눌러 주세요."),
    NAME("앨범 이름을 정한 다음\n'추가'를 눌러 주세요."),
    /** 앨범 화면에 있을 때 */
    PHOTO_TAB("아래 빨간 테두리의\n'사진'을 눌러 주세요.", arrow = true),
    /** 새 앨범에 처음 넣을 때. 사진을 짧게 눌러 고르고 '완료'를 누르는 방식입니다. */
    PICKER_SELECT("넣을 사진을 눌러 고른 뒤\n오른쪽 위 '완료'를 눌러요.", picking = true),
    /** 사진을 골라 '완료'가 생긴 상태 */
    PICKER_DONE("오른쪽 위 빨간 테두리의\n'완료'를 눌러 주세요.", picking = true),
    /** "이미지 n개를 복사하거나 이동할까요?" 창 */
    CONFIRM_TRANSFER("'복사'는 사진이 남고\n'이동'은 사진을 옮겨요.\n하나를 눌러 주세요."),
    /** 사진 화면인 것이 확실할 때 */
    SELECT("사진을 길게 누른 뒤\n더 누르거나 끌어 주세요.", picking = true),
    /** 고르기 화면이 이미 열려 있고 아직 고른 사진이 없을 때 */
    SELECT_READY("넣을 사진을 누르거나\n끌어서 골라 주세요.", picking = true),
    /** 어느 화면인지 알 수 없을 때. 이미 사진 화면일 수 있으므로 고르기를 먼저 말합니다. */
    SELECT_UNSURE("넣을 사진을 길게 눌러요.\n사진이 안 보이면\n'사진'이나 뒤로(<)를 눌러요.", picking = true),
    SELECT_MORE("다 골랐으면 아래\n빨간 테두리의\n'더보기(…)'를 눌러요.", picking = true),
    FIND_MORE("다 골랐으면\n아래 '더보기(…)'를 눌러요.", picking = true),
    TRANSFER("'앨범으로 복사'는 사진이 남고\n'앨범으로 이동'은 옮겨요.\n하나를 눌러 주세요."),
    PICK_ALBUM("방금 만든 앨범을\n눌러 주세요."),
    PICK_EXISTING("넣고 싶은 앨범을\n눌러 주세요."),
    /** 사진을 넣은 뒤. 다음에 할 일을 고르는 단추를 보여 줍니다. */
    FINISHED("다음에 무엇을\n할까요?"),
}

/**
 * @param targets 눌러야 할 단추. 빨간 테두리를 두릅니다.
 * @param open 테두리 없이 밝게만 남길 곳(이름 입력창, 키보드)
 */
data class GuideResult(
    val stage: GuideStage,
    val targets: List<Area> = emptyList(),
    val open: List<Area> = emptyList(),
    /** '다 넣었어요' 단추를 보여 줄지. 화면을 보고 끝난 것을 알지 못할 때를 위한 것입니다. */
    val canFinish: Boolean = false,
    /** 설명창이 가리면 안 되는 아래쪽 영역(사진·앨범 탭) */
    val keepClear: Area? = null,
)

/** 아래쪽 탭 */
enum class GalleryTab(val label: String) { PHOTOS("사진"), ALBUMS("앨범") }

/** 지금까지 어디까지 왔는지 기억합니다. */
data class GuideMemory(
    val route: Route = Route.NEW_ALBUM,
    /** 넣을 앨범이 준비됐는지. 새 앨범은 이름 입력 창이 나온 뒤부터입니다. */
    val albumReady: Boolean = false,
    val photosReached: Boolean = false,
    /** 새로 만든 앨범의 이름. 앨범 고르는 화면에서 그 앨범을 가리키는 데만 씁니다. */
    val albumName: String = "",
    /** 마지막으로 누른 아래 탭. 선택 표시를 알 수 없는 휴대폰에서 씁니다. */
    val tappedTab: GalleryTab? = null,
    /** 지금 복사/이동을 고른 상태인지 */
    val transferShown: Boolean = false,
    /** 복사/이동 메뉴가 한 번이라도 나왔는지 */
    val transferred: Boolean = false,
    val pickerShown: Boolean = false,
    /** "복사하거나 이동할까요?" 창이 나온 상태인지 */
    val confirmShown: Boolean = false,
    /** 끝난 것으로 보이는 화면이 잠깐 지나가는 것인지 확인하기 위한 표시 */
    val finishSeen: Boolean = false,
    /** 사진 넣기를 마치고 다음 할 일을 고르는 중인지 */
    val finished: Boolean = false,
) {
    companion object {
        fun start(route: Route) = GuideMemory(route = route, albumReady = route == Route.EXISTING_ALBUM)
    }
}

data class Analysis(val result: GuideResult, val memory: GuideMemory)

private fun List<ScreenItem>.findLabel(candidates: List<String>): ScreenItem? =
    candidates.firstNotNullOfOrNull { wanted -> firstOrNull { wanted in it.labels } }

/** 아래쪽 탭. 설명 글이 "앨범 탭, 2/3"처럼 되어 있는 경우도 찾습니다. */
private fun List<ScreenItem>.findTab(name: String): List<ScreenItem> =
    filter { item ->
        item.labels.any { it == name || (it.startsWith(name) && ("탭" in it || it.startsWith("$name,"))) }
    }

/**
 * 누른 것이 아래쪽 탭이면 어느 탭인지 알려 줍니다.
 * 위치를 알면 화면 아래 4분의 1 안에서 누른 것만 탭으로 봅니다.
 */
fun tappedTab(item: ScreenItem, screen: Area): GalleryTab? {
    if (item.area != Area.UNKNOWN && item.area.centerY < screen.height * 3 / 4) return null
    return GalleryTab.entries.firstOrNull { listOf(item).findTab(it.label).isNotEmpty() }
}

/**
 * '만들 항목 선택' 창을 찾습니다.
 */
private fun findChooser(items: List<ScreenItem>): GuideResult? {
    val titles = items.filter { item -> item.labels.any { "만들 항목" in it } }
    val siblings = items.filter { item -> item.labels.any { it in chooserSiblings } }
    val markers = titles + siblings
    if (markers.isEmpty()) return null

    // 아래쪽 탭에 있는 '앨범'은 제외합니다. 남은 것 중 창의 다른 항목과 가장 가까운 것을 고릅니다.
    val photoTabs = items.findTab("사진")
    val album = items
        .filter { item -> "앨범" in item.labels && !item.selected }
        .filter { item -> photoTabs.none { kotlin.math.abs(it.area.centerY - item.area.centerY) < item.area.height } }
        .minByOrNull { item ->
            markers.minOf {
                kotlin.math.abs(it.area.centerY - item.area.centerY) +
                    kotlin.math.abs(it.area.centerX - item.area.centerX)
            }
        } ?: return null

    return GuideResult(GuideStage.CHOOSER, listOf(album.area))
}

/** "이미지 n개를 복사하거나 이동할까요?" 창이면 복사·이동 단추를 가리킵니다. */
private fun findConfirm(items: List<ScreenItem>): GuideResult? {
    val copy = items.findLabel(listOf("복사")) ?: return null
    val move = items.findLabel(listOf("이동")) ?: return null
    val questions = items.filter { item -> item.labels.any { "복사하거나 이동" in it } }
    val cancel = items.findLabel(listOf("취소"))
    if (questions.isEmpty() && cancel == null) return null
    return GuideResult(GuideStage.CONFIRM_TRANSFER, listOf(copy.area, move.area))
}

/**
 * 사진을 고르면 화면 오른쪽 위에 생기는 '완료' 단추.
 * 키보드나 다른 창의 '완료'와 헷갈리지 않도록 위치도 확인합니다.
 */
private fun findDoneButton(items: List<ScreenItem>, screen: Area): ScreenItem? =
    items.firstOrNull { item ->
        item.labels.any { doneLabel.matches(it) } &&
            item.area.centerY < screen.height / 4 && item.area.centerX > screen.width / 2
    }

/** 앨범 목록이 보이는 화면인지 */
private fun looksLikeAlbumList(items: List<ScreenItem>): Boolean =
    commonAlbumNames.count { name -> items.any { name in it.labels } } >= 2

private fun isNameDialog(items: List<ScreenItem>) =
    // 검색창과 구분하기 위해 확인 단추와 '앨범'이라는 글자가 함께 있는지 봅니다.
    items.any { it.editable } && items.findLabel(confirmLabels) != null &&
        items.any { item -> item.labels.any { "앨범" in it } }

/** 고른 사진 수. 사진을 고르는 화면이 아니면 null */
private fun selectedCount(items: List<ScreenItem>): Int? {
    val labels = items.flatMap { it.labels }
    labels.filterNot { "탭" in it }.firstNotNullOfOrNull { selectionCount.find(it) }
        ?.let { return it.groupValues[1].toInt() }
    if (labels.any { it == "항목 선택" || it == "사진 선택" }) return 0
    // 개수 글자를 찾지 못해도 '전체'와 '공유', '삭제'가 함께 있으면 고르는 화면으로 봅니다.
    val selecting = labels.any { it == "전체" || it == "모두" || it == "전체 선택" } &&
        "공유" in labels && "삭제" in labels
    return if (selecting) 1 else null
}

fun analyzeGallery(
    items: List<ScreenItem>,
    memory: GuideMemory,
    screen: Area,
    keyboard: Area? = null,
): Analysis {
    // 다음 할 일을 고르기 전까지는 화면이 바뀌어도 그대로 묻습니다.
    if (memory.finished) return Analysis(GuideResult(GuideStage.FINISHED), memory)

    // 사진을 넣는 중에 나오는 창은 새 앨범의 이름 입력으로 보지 않습니다.
    if (memory.route == Route.NEW_ALBUM && !memory.transferred && isNameDialog(items)) {
        val typed = items.firstOrNull { it.editable }?.text?.trim().orEmpty()
        return Analysis(
            nameResult(items, screen, keyboard),
            GuideMemory(
                route = memory.route, albumReady = true, tappedTab = memory.tappedTab, albumName = typed,
            ),
        )
    }
    if (!memory.albumReady) return Analysis(beforeName(items), memory)

    val analysis = afterName(items, memory, screen)
    val stage = analysis.result.stage
    val canFinish = analysis.memory.transferred &&
        stage !in listOf(
            GuideStage.TRANSFER, GuideStage.CONFIRM_TRANSFER, GuideStage.FINISHED,
            // 사진을 고르는 중인 화면은 아직 넣기 전입니다.
            GuideStage.PICKER_DONE, GuideStage.SELECT_MORE,
        )
    return analysis.copy(result = analysis.result.copy(canFinish = canFinish))
}

/** 앨범을 만들기까지 */
/** 이름 입력 창: '추가'를 가리키고, 입력창과 키보드는 가리지 않습니다. */
private fun nameResult(items: List<ScreenItem>, screen: Area, keyboard: Area?): GuideResult {
    val confirm = items.findLabel(confirmLabels) ?: return GuideResult(GuideStage.NAME)
    val fields = items.filter { it.editable }.map { it.area }
    // 키보드는 갤러리 화면의 글자로는 보이지 않아, 따로 받은 위치를 밝게 남깁니다.
    val keys = keyboard?.let { Area(0, it.top, screen.width, screen.height) }
    return GuideResult(GuideStage.NAME, listOf(confirm.area), fields + listOfNotNull(keys))
}

private fun beforeName(items: List<ScreenItem>): GuideResult {
    findChooser(items)?.let { return it }

    // '사진' 탭이 선택된 것이 확실할 때만 '앨범' 탭을 먼저 가리킵니다.
    val albumTabs = items.findTab("앨범")
    if (items.findTab("사진").any { it.isOn } && albumTabs.none { it.isOn }) {
        albumTabs.lastOrNull()?.let { return GuideResult(GuideStage.ALBUM_TAB, listOf(it.area)) }
    }

    items.findLabel(plusLabels)?.let { return GuideResult(GuideStage.PLUS, listOf(it.area)) }
    return GuideResult(GuideStage.FIND_PLUS)
}

/** 앨범이 준비된 다음, 사진을 넣기까지 */
private fun afterName(items: List<ScreenItem>, memory: GuideMemory, screen: Area): Analysis {
    val pickStage =
        if (memory.route == Route.NEW_ALBUM) GuideStage.PICK_ALBUM else GuideStage.PICK_EXISTING
    // 새로 만든 앨범은 이름을 알고 있으면 가리킵니다. 있는 앨범은 사용자가 고릅니다.
    val newAlbum = if (pickStage == GuideStage.PICK_ALBUM && memory.albumName.isNotEmpty()) {
        items.firstOrNull { !it.editable && memory.albumName in it.labels }
    } else {
        null
    }
    val pick = GuideResult(pickStage, listOfNotNull(newAlbum?.area))

    // '완료' 다음에 나오는 "복사하거나 이동할까요?" 창
    findConfirm(items)?.let {
        return Analysis(
            it,
            memory.copy(
                photosReached = true, confirmShown = true, transferred = true,
                transferShown = false, pickerShown = false, finishSeen = false,
            ),
        )
    }

    // '더보기' 메뉴의 '앨범으로 복사/이동'
    val copy = items.findLabel(copyLabels)
    val move = items.findLabel(moveLabels)
    if (copy != null || move != null) {
        return Analysis(
            GuideResult(GuideStage.TRANSFER, listOfNotNull(copy?.area, move?.area)),
            memory.copy(
                photosReached = true, transferShown = true, transferred = true,
                confirmShown = false, pickerShown = false, finishSeen = false,
            ),
        )
    }

    val choosingAlbum = items.any { item -> item.labels.any { "앨범 선택" in it || "앨범을 선택" in it } }
    if (memory.transferred && choosingAlbum) {
        return Analysis(
            pick,
            memory.copy(transferShown = true, pickerShown = true, finishSeen = false),
        )
    }

    val photoTabs = items.findTab("사진")
    val albumTabs = items.findTab("앨범")
    val markedPhotos = photoTabs.any { it.isOn }
    val markedAlbums = albumTabs.any { it.isOn }
    // 화면에 선택 표시가 하나도 없을 때만 앨범 목록의 내용과 마지막으로 누른 탭을 봅니다.
    val unmarked = !markedPhotos && !markedAlbums
    val albumList = unmarked && looksLikeAlbumList(items)
    // '앨범'을 눌렀어도 뒤로 가기로 벗어났을 수 있어, 앨범 화면의 ＋ 단추도 보일 때만 믿습니다.
    val albumsOn = markedAlbums || albumList ||
        (unmarked && memory.tappedTab == GalleryTab.ALBUMS && items.findLabel(plusLabels) != null)
    val photosOn = markedPhotos || (unmarked && !albumList && memory.tappedTab == GalleryTab.PHOTOS)
    val onPhotos = photosOn && !albumsOn

    val bottomLine = (items.maxOfOrNull { it.area.bottom } ?: 0) * 3 / 4
    val tabArea = (photoTabs + albumTabs).map { it.area }
        // 화면 위쪽의 제목 글자는 아래 탭이 아닙니다.
        .filter { it.centerY >= bottomLine }
        .reduceOrNull(Area::union)

    val selecting = selectedCount(items)
    val done = findDoneButton(items, screen)
    // '0개 선택'이라고 분명히 적힌 경우가 아니면, '완료'가 보이는 것은 사진을 골랐다는 뜻입니다.
    val noneChosen = items.any { item -> item.labels.any { selectionCount.find(it)?.groupValues?.get(1) == "0" } }
    // 복사·이동을 고른 직후에는 화면이 바뀌는 중일 수 있어 아래의 마무리 판단으로 넘깁니다.
    val choosingDone = memory.transferShown || memory.confirmShown

    // 앨범 화면에 있으면 '사진' 탭으로 안내합니다.
    val photoTab = photoTabs.lastOrNull()
    // '완료'가 보일 때는 화면에서 앨범 화면인 것이 분명한 경우에만 탭 안내를 합니다.
    val albumsShown = if (done != null && !noneChosen) markedAlbums || albumList else albumsOn
    val nothingChosen = if (done != null) !noneChosen && !markedAlbums && !albumList else (selecting ?: 0) > 0
    if (albumsShown && !photosOn && photoTab != null && !choosingDone && !nothingChosen) {
        val tabs = tabArea ?: photoTab.area
        return Analysis(GuideResult(GuideStage.PHOTO_TAB, listOf(photoTab.area)), memory)
    }

    // 오른쪽 위에 '완료'가 있으면 새 앨범에 넣을 사진을 고르는 화면입니다.
    if (done != null) {
        val next = memory.copy(
            photosReached = true, transferShown = false, confirmShown = false,
            pickerShown = false, finishSeen = false,
        )
        val result = if (noneChosen) {
            GuideResult(GuideStage.PICKER_SELECT, keepClear = tabArea)
        } else {
            GuideResult(GuideStage.PICKER_DONE, listOf(done.area), keepClear = tabArea)
        }
        return Analysis(result, next)
    }

    if (selecting != null) {
        // 메뉴를 닫고 고르는 화면으로 돌아온 경우도 여기서 다시 안내합니다.
        val next = memory.copy(
            photosReached = true, transferShown = false, confirmShown = false,
            pickerShown = false, finishSeen = false,
        )
        // 같은 이름이 위에도 있을 수 있어 가장 아래에 있는 단추를 고릅니다.
        val more = items.filter { item -> item.labels.any { it in moreLabels } }.maxByOrNull { it.area.centerY }
        val result = when {
            selecting == 0 && memory.route == Route.NEW_ALBUM && !memory.transferred ->
                GuideResult(GuideStage.PICKER_SELECT, keepClear = tabArea)
            selecting == 0 -> GuideResult(GuideStage.SELECT_READY, keepClear = tabArea)
            more != null -> GuideResult(GuideStage.SELECT_MORE, listOf(more.area))
            else -> GuideResult(GuideStage.FIND_MORE)
        }
        return Analysis(result, next)
    }

    if (choosingDone) {
        // '더보기' 방식은 앨범 고르는 창이 닫혔거나 사진 화면으로 돌아와야 끝난 것으로 봅니다.
        if (memory.transferShown && !memory.pickerShown && !onPhotos) {
            return Analysis(pick, memory.copy(finishSeen = false))
        }
        // 창이 바뀌는 순간을 끝으로 잘못 보지 않도록 두 번 연속 확인합니다.
        return if (memory.finishSeen) {
            Analysis(GuideResult(GuideStage.FINISHED), memory.copy(finished = true))
        } else {
            val waiting = if (memory.confirmShown) GuideResult(GuideStage.PICKER_SELECT) else pick
            Analysis(waiting, memory.copy(finishSeen = true))
        }
    }

    val next = if (onPhotos) memory.copy(photosReached = true) else memory
    // 새 앨범에 처음 넣을 때는 '완료' 방식, 그 밖에는 길게 눌러 '더보기'를 쓰는 방식입니다.
    val stage = when {
        memory.route == Route.NEW_ALBUM && !memory.transferred -> GuideStage.PICKER_SELECT
        onPhotos || memory.photosReached -> GuideStage.SELECT
        else -> GuideStage.SELECT_UNSURE
    }
    return Analysis(GuideResult(stage, keepClear = tabArea), next)
}
