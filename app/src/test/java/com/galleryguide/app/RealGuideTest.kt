package com.galleryguide.app

import org.junit.Assert.assertEquals
import org.junit.Test

class RealGuideTest {
    private val screen = Area(0, 0, 1080, 2400)

    private fun tab(name: String, left: Int, on: Boolean = false) =
        ScreenItem(text = name, selected = on, area = Area(left, 2200, left + 300, 2300))

    /** 아래 탭 세 개. [on]이 null이면 선택 표시를 알 수 없는 휴대폰 */
    private fun tabs(on: String? = null) =
        listOf(tab("사진", 0, on == "사진"), tab("앨범", 360, on == "앨범"), tab("스토리", 720, on == "스토리"))

    private val plus = ScreenItem(description = "만들기", area = Area(700, 120, 800, 220))
    private val albumNames = listOf(ScreenItem(text = "카메라"), ScreenItem(text = "스크린샷"))
    private val bottomMore = ScreenItem(text = "더보기", area = Area(800, 2250, 1000, 2350))
    private val selection = listOf(ScreenItem(text = "2개 선택"), bottomMore)
    private val menu = listOf(
        ScreenItem(text = "클립보드에 복사", area = Area(600, 1800, 1000, 1880)),
        ScreenItem(text = "앨범으로 복사", area = Area(600, 1900, 1000, 1980)),
        ScreenItem(text = "앨범으로 이동", area = Area(600, 2000, 1000, 2080)),
    )
    private val picker = listOf(plus, ScreenItem(text = "가족"), ScreenItem(text = "카메라"))
    private val chooser = listOf(
        ScreenItem(text = "앨범", area = Area(150, 1050, 900, 1150)),
        ScreenItem(text = "자동 업데이트 앨범", area = Area(150, 1180, 900, 1280)),
        ScreenItem(text = "그룹", area = Area(150, 1310, 900, 1410)),
        ScreenItem(text = "공유 앨범", area = Area(150, 1440, 900, 1540)),
    )
    private val nameDialog = listOf(
        ScreenItem(text = "앨범 만들기", area = Area(130, 1050, 500, 1130)),
        ScreenItem(text = "손주", editable = true, area = Area(80, 1160, 1000, 1260)),
        ScreenItem(text = "취소", area = Area(650, 1320, 780, 1400)),
        ScreenItem(text = "추가", area = Area(830, 1320, 960, 1400)),
    )
    private val photos = tabs() + ScreenItem(text = "12월 1일")

    private fun run(items: List<ScreenItem>, memory: GuideMemory = GuideMemory(), keyboard: Area? = null) =
        analyzeGallery(items, memory, screen, keyboard)

    private fun stage(items: List<ScreenItem>, memory: GuideMemory = GuideMemory()) = run(items, memory).result.stage

    /** 화면들을 차례로 지나간 뒤의 결과 */
    private fun walk(vararg screens: List<ScreenItem>): Analysis =
        screens.drop(1).fold(run(screens.first())) { analysis, items -> run(items, analysis.memory) }

    private val picked get() = walk(selection, menu, picker)

    @Test
    fun `앨범이나 스토리 화면에서는 사진 탭만 가리킨다`() {
        listOf("앨범", "스토리").forEach { on ->
            val result = run(tabs(on)).result
            assertEquals(GuideResult(GuideStage.PHOTO_TAB, listOf(tabs()[0].area)), result)
        }
        assertEquals(GuideStage.PHOTO_TAB, stage(tabs() + albumNames))
    }

    @Test
    fun `시작할 때 앨범을 만들라고 하지 않고 사진부터 안내한다`() {
        assertEquals(GuideStage.SELECT, stage(tabs("사진")))
        assertEquals(GuideStage.SELECT_UNSURE, stage(photos))
        assertEquals(GuideStage.SELECT, stage(photos, GuideMemory(tappedTab = GalleryTab.PHOTOS)))
    }

    @Test
    fun `사진을 고르는 동안에는 까맣게 덮지 않고 더보기에 테두리만 두른다`() {
        val result = run(selection).result
        assertEquals(GuideResult(GuideStage.SELECT_MORE, listOf(bottomMore.area)), result)
        assertEquals(false, result.stage.black)
    }

    @Test
    fun `메뉴에서는 앨범으로 복사와 이동만 가리키고 클립보드 복사는 제외한다`() {
        val result = walk(selection, menu).result
        assertEquals(GuideResult(GuideStage.TRANSFER, listOf(menu[1].area, menu[2].area)), result)
    }

    @Test
    fun `앨범 선택 화면에서는 더하기에 테두리를 두르고 앨범은 가리지 않는다`() {
        val result = picked.result
        assertEquals(GuideStage.PICK_ALBUM, result.stage)
        assertEquals(listOf(plus.area), result.targets)
        assertEquals(false, result.stage.black)
        // 고르기 전에 실수로 끝내지 않도록 '다 넣었어요'를 보이지 않습니다.
        assertEquals(false, result.canFinish)
    }

    @Test
    fun `있는 앨범을 눌러 사진 화면으로 돌아오면 다음 할 일을 묻는다`() {
        val first = run(photos, picked.memory)
        assertEquals(GuideStage.PICK_ALBUM, first.result.stage)
        assertEquals(GuideStage.FINISHED, run(photos, first.memory).result.stage)
    }

    @Test
    fun `더하기를 누르면 앨범만 가리키고 이름 창에서는 추가를 가리킨다`() {
        val kind = run(chooser, picked.memory)
        assertEquals(GuideResult(GuideStage.CHOOSER, listOf(chooser[0].area)), kind.result)
        val name = run(nameDialog, kind.memory, keyboard = Area(0, 1500, 1080, 2300)).result
        assertEquals(listOf(nameDialog[3].area), name.targets)
        assertEquals(listOf(nameDialog[1].area, Area(0, 1500, 1080, 2400)), name.open)
    }

    @Test
    fun `이름을 정하면 바로 들어가므로 다음 할 일을 묻는다`() {
        val named = run(nameDialog, run(chooser, picked.memory).memory)
        val first = run(photos, named.memory)
        assertEquals(GuideStage.FINISHED, run(photos, first.memory).result.stage)
    }

    @Test
    fun `만든 앨범이 보이는 앨범 화면으로 가도 끝난 것으로 본다`() {
        val named = run(nameDialog, picked.memory)
        val albums = picker + ScreenItem(text = "손주")
        val first = run(albums, named.memory)
        assertEquals(GuideStage.FINISHED, run(albums, first.memory).result.stage)
    }

    @Test
    fun `이름 창을 취소하면 다시 앨범 선택을 안내한다`() {
        val named = run(nameDialog, picked.memory)
        val back = run(picker, named.memory)
        assertEquals(GuideStage.PICK_ALBUM, back.result.stage)
        assertEquals(false, back.memory.nameShown)
        assertEquals(GuideStage.PICK_ALBUM, run(picker, back.memory).result.stage)
    }

    @Test
    fun `앨범 선택을 취소하고 고르는 화면으로 돌아오면 다시 더보기를 안내한다`() {
        val back = run(selection, picked.memory)
        assertEquals(GuideStage.SELECT_MORE, back.result.stage)
        assertEquals(false, back.result.canFinish)
    }

    @Test
    fun `메뉴가 닫히며 고르는 화면이 잠깐 보여도 앨범 선택을 알아본다`() {
        assertEquals(GuideStage.PICK_ALBUM, walk(selection, menu, selection, picker).result.stage)
    }

    @Test
    fun `복사나 이동을 고르기 전에는 이름 창이나 항목 창을 따로 안내하지 않는다`() {
        assertEquals(false, stage(nameDialog) == GuideStage.NAME)
        assertEquals(false, stage(chooser) == GuideStage.CHOOSER)
    }

    @Test
    fun `알 수 없는 화면에서는 다 넣었어요 단추를 보여 준다`() {
        val unknown = walk(selection, menu, selection, listOf(ScreenItem(text = "알 수 없는 화면"))).result
        assertEquals(true, unknown.canFinish)
        assertEquals(false, run(photos).result.canFinish)
    }

    @Test
    fun `다음 할 일을 고르기 전까지는 계속 묻는다`() {
        assertEquals(GuideStage.FINISHED, stage(tabs("앨범"), GuideMemory(finished = true)))
    }

    @Test
    fun `복사하거나 이동할까요 창이 나오면 복사와 이동만 가리킨다`() {
        val confirm = listOf(
            ScreenItem(text = "이미지 2개를 복사하거나 이동할까요?"),
            ScreenItem(text = "취소", area = Area(1, 1, 2, 2)),
            ScreenItem(text = "복사", area = Area(3, 3, 4, 4)),
            ScreenItem(text = "이동", area = Area(5, 5, 6, 6)),
        )
        val result = run(confirm).result
        assertEquals(GuideResult(GuideStage.CONFIRM_TRANSFER, listOf(confirm[2].area, confirm[3].area)), result)
    }

    @Test
    fun `아래쪽에서 누른 것만 탭으로 본다`() {
        fun item(text: String, top: Int) = ScreenItem(text = text, area = Area(0, top, 500, top + 100))
        assertEquals(GalleryTab.PHOTOS, tappedTab(item("사진", 2200), screen))
        assertEquals(GalleryTab.STORIES, tappedTab(item("스토리", 2200), screen))
        assertEquals(null, tappedTab(item("앨범", 1050), screen))
        assertEquals(GalleryTab.PHOTOS, tappedTab(ScreenItem(text = "사진"), screen))
        assertEquals(null, tappedTab(ScreenItem(text = "사진 추가"), screen))
    }
}
