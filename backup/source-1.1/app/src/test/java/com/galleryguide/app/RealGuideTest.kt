package com.galleryguide.app

import org.junit.Assert.assertEquals
import org.junit.Test

class RealGuideTest {
    private val screen = Area(0, 0, 1080, 2400)
    private val plus = ScreenItem(description = "만들기", area = Area(800, 100, 900, 200))
    private fun tabs(album: Boolean) = listOf(
        ScreenItem(text = "사진", selected = !album, area = Area(0, 2200, 500, 2300)),
        ScreenItem(text = "앨범", selected = album, area = Area(500, 2200, 1000, 2300)),
    )
    private val chooser = listOf(
        ScreenItem(text = "만들 항목 선택", area = Area(150, 900, 900, 1000)),
        ScreenItem(text = "앨범", area = Area(150, 1050, 900, 1150)),
        ScreenItem(text = "그룹", area = Area(150, 1180, 900, 1280)),
    )
    private val named = GuideMemory(albumReady = true)
    private val existingRoute = GuideMemory.start(Route.EXISTING_ALBUM)
    private val bottomMore = ScreenItem(text = "더보기", area = Area(800, 2250, 1000, 2350))

    private fun run(items: List<ScreenItem>, memory: GuideMemory = GuideMemory(), keyboard: Area? = null) =
        analyzeGallery(items, memory, screen, keyboard)

    private fun stage(items: List<ScreenItem>, memory: GuideMemory = GuideMemory()) =
        run(items, memory).result.stage

    @Test
    fun `사진 탭에서는 앨범 탭을 가리킨다`() {
        assertEquals(GuideStage.ALBUM_TAB, stage(tabs(album = false) + plus))
    }

    @Test
    fun `앨범 탭에서는 더하기 단추를 가리키고 점 세 개는 가리키지 않는다`() {
        val result = run(tabs(album = true) + plus).result
        assertEquals(GuideResult(GuideStage.PLUS, listOf(plus.area)), result)
        assertEquals(GuideStage.FIND_PLUS, stage(tabs(album = true) + ScreenItem(description = "옵션 더보기")))
    }

    @Test
    fun `만들 항목 창에서는 앨범 단추만 가리킨다`() {
        val result = run(chooser).result
        assertEquals(GuideResult(GuideStage.CHOOSER, listOf(chooser[1].area)), result)
    }

    @Test
    fun `한 화면 안의 선택 창에서는 아래 탭이 아닌 앨범을 고른다`() {
        assertEquals(listOf(chooser[1].area), run(tabs(album = true) + chooser).result.targets)
    }

    @Test
    fun `사진을 고르면 가장 아래의 더보기만 가리킨다`() {
        val topMore = ScreenItem(description = "옵션 더보기", area = Area(900, 100, 1000, 200))
        val result = run(listOf(ScreenItem(text = "2개 선택됨"), topMore, bottomMore), named).result
        assertEquals(GuideResult(GuideStage.SELECT_MORE, listOf(bottomMore.area)), result)
    }

    @Test
    fun `앨범으로 복사와 이동을 모두 감싼다`() {
        val copy = ScreenItem(text = "앨범으로 복사", area = Area(1, 1, 2, 2))
        val move = ScreenItem(text = "앨범으로 이동", area = Area(3, 3, 4, 4))
        val result = run(listOf(copy, move), named).result
        assertEquals(GuideResult(GuideStage.TRANSFER, listOf(copy.area, move.area)), result)
    }

    @Test
    fun `메뉴를 닫으면 다시 더보기를 가리킨다`() {
        val chosen = named.copy(transferShown = true, transferred = true)
        assertEquals(GuideStage.SELECT_MORE, stage(listOf(ScreenItem(text = "1개 선택"), bottomMore), chosen))
    }

    private val copyMenu = listOf(ScreenItem(text = "앨범으로 복사"))
    private val picker = listOf(ScreenItem(text = "앨범 선택"), ScreenItem(text = "가족"))

    @Test
    fun `앨범 고르는 창이 닫히면 다음 할 일을 묻는다`() {
        val picking = run(picker, run(copyMenu, named).memory)
        assertEquals(GuideStage.PICK_ALBUM, picking.result.stage)
        // 창이 바뀌는 한 순간만으로는 끝으로 보지 않습니다.
        val first = run(listOf(ScreenItem(text = "가족")), picking.memory)
        assertEquals(GuideStage.PICK_ALBUM, first.result.stage)
        assertEquals(GuideStage.FINISHED, run(listOf(ScreenItem(text = "가족")), first.memory).result.stage)
    }

    @Test
    fun `다음 할 일을 고르기 전까지는 화면이 바뀌어도 계속 묻는다`() {
        assertEquals(GuideStage.FINISHED, stage(tabs(album = true) + plus, named.copy(finished = true)))
    }

    @Test
    fun `화면으로 알 수 없을 때는 다 넣었어요 단추를 보여 준다`() {
        val chosen = run(copyMenu, named).memory
        val unknown = run(listOf(ScreenItem(text = "알 수 없는 화면")), chosen).result
        assertEquals(true, unknown.canFinish)
        assertEquals(false, run(tabs(album = false), named).result.canFinish)
    }

    @Test
    fun `있는 앨범에 넣기는 사진 탭부터 안내하고 앨범을 만들게 하지 않는다`() {
        val memory = GuideMemory.start(Route.EXISTING_ALBUM)
        assertEquals(GuideStage.PHOTO_TAB, stage(tabs(album = true) + plus, memory))
        assertEquals(GuideStage.SELECT, stage(tabs(album = false), memory))
        val dialog = listOf(ScreenItem(text = "앨범"), ScreenItem(editable = true), ScreenItem(text = "추가"))
        assertEquals(false, stage(dialog, memory) == GuideStage.NAME)
        assertEquals(GuideStage.PICK_EXISTING, stage(picker, run(copyMenu, memory).memory))
    }


    @Test
    fun `아래쪽에서 누른 것만 탭으로 본다`() {
        fun item(text: String, top: Int) = ScreenItem(text = text, area = Area(0, top, 500, top + 100))
        assertEquals(GalleryTab.PHOTOS, tappedTab(item("사진", 2200), screen))
        assertEquals(GalleryTab.ALBUMS, tappedTab(item("앨범", 2200), screen))
        assertEquals(null, tappedTab(item("앨범", 1050), screen))
        assertEquals(null, tappedTab(item("더보기", 2200), screen))
        // 위치를 알 수 없으면 이름만으로 판단합니다.
        assertEquals(GalleryTab.PHOTOS, tappedTab(ScreenItem(text = "사진"), screen))
        assertEquals(null, tappedTab(ScreenItem(text = "사진 추가"), screen))
    }

    private val unmarkedTabs = listOf(
        ScreenItem(text = "사진", area = Area(0, 2200, 500, 2300)),
        ScreenItem(text = "앨범", area = Area(500, 2200, 1000, 2300)),
    )
    private val albumNames = listOf(ScreenItem(text = "카메라"), ScreenItem(text = "스크린샷"))
    private val doneButton = ScreenItem(text = "완료", area = Area(900, 100, 1050, 200))
    private val confirm = listOf(
        ScreenItem(text = "이미지 2개를 복사하거나 이동할까요?", area = Area(150, 900, 900, 1000)),
        ScreenItem(text = "취소", area = Area(150, 1100, 350, 1200)),
        ScreenItem(text = "복사", area = Area(450, 1100, 650, 1200)),
        ScreenItem(text = "이동", area = Area(750, 1100, 950, 1200)),
    )

    @Test
    fun `앨범 화면이면 사진 탭 단추만 가리킨다`() {
        val result = run(tabs(album = true), named).result
        assertEquals(GuideResult(GuideStage.PHOTO_TAB, listOf(tabs(album = true)[0].area)), result)
    }

    @Test
    fun `선택 표시가 없어도 앨범 목록이 보이면 사진 탭을 가리킨다`() {
        listOf(named, existingRoute).forEach { memory ->
            assertEquals(GuideStage.PHOTO_TAB, stage(unmarkedTabs + albumNames, memory))
        }
        // 이름 하나만으로는 앨범 화면이라고 보지 않습니다.
        assertEquals(GuideStage.SELECT_UNSURE, stage(unmarkedTabs + albumNames.take(1), existingRoute))
    }

    @Test
    fun `누른 탭 기록으로도 화면을 알 수 있다`() {
        val onAlbums = existingRoute.copy(tappedTab = GalleryTab.ALBUMS)
        assertEquals(GuideStage.PHOTO_TAB, stage(unmarkedTabs + plus, onAlbums))
        val onPhotos = existingRoute.copy(tappedTab = GalleryTab.PHOTOS)
        assertEquals(GuideStage.SELECT, stage(unmarkedTabs, onPhotos))
    }

    @Test
    fun `새 앨범의 첫 안내와 있는 앨범의 안내 문구는 다르다`() {
        assertEquals(GuideStage.PICKER_SELECT, stage(tabs(album = false), named))
        assertEquals(GuideStage.SELECT, stage(tabs(album = false), existingRoute))
    }

    @Test
    fun `완료 단추가 있으면 완료만 남기고 까맣게 덮는다`() {
        val result = run(listOf(ScreenItem(text = "2개 선택"), doneButton), named).result
        assertEquals(GuideStage.PICKER_DONE, result.stage)
        assertEquals(listOf(doneButton.area), result.targets)
        // 밝게 남기는 곳은 '완료' 하나뿐입니다.
        assertEquals(emptyList<Area>(), result.open)
        assertEquals(GuideStage.PICKER_SELECT, stage(listOf(ScreenItem(text = "0개 선택"), doneButton), named))
    }

    @Test
    fun `제목이 항목 선택 그대로여도 완료가 생기면 완료를 안내한다`() {
        assertEquals(GuideStage.PICKER_DONE, stage(listOf(ScreenItem(text = "항목 선택"), doneButton), named))
    }

    @Test
    fun `숫자가 붙은 완료 단추도 알아본다`() {
        listOf("완료 (1)", "완료(2)", "완료 3", "완료, 버튼").forEach { label ->
            val button = doneButton.copy(text = label)
            assertEquals(label, GuideStage.PICKER_DONE, stage(listOf(ScreenItem(text = "1개 선택"), button), named))
        }
    }

    @Test
    fun `아래쪽의 완료는 사진 고르기의 완료로 보지 않는다`() {
        val keyboard = doneButton.copy(area = Area(900, 2200, 1050, 2300))
        assertEquals(false, stage(listOf(keyboard), named) == GuideStage.PICKER_DONE)
    }

    @Test
    fun `누른 탭 기록이 남아 있어도 완료가 생기면 완료를 안내한다`() {
        val stale = named.copy(tappedTab = GalleryTab.ALBUMS)
        assertEquals(GuideStage.PICKER_DONE, stage(unmarkedTabs + plus + doneButton, stale))
    }

    @Test
    fun `복사하거나 이동할까요 창에서는 복사와 이동만 가리키고 취소는 남기지 않는다`() {
        val result = run(confirm, named).result
        assertEquals(GuideResult(GuideStage.CONFIRM_TRANSFER, listOf(confirm[2].area, confirm[3].area)), result)
    }

    @Test
    fun `복사를 고르면 다음 할 일을 묻는다`() {
        val chosen = run(confirm, named).memory
        val first = run(listOf(ScreenItem(text = "가족")), chosen)
        assertEquals(false, first.result.stage == GuideStage.FINISHED)
        assertEquals(GuideStage.FINISHED, run(listOf(ScreenItem(text = "가족")), first.memory).result.stage)
    }

    @Test
    fun `취소해서 고르는 화면으로 돌아오면 다시 완료를 안내한다`() {
        val chosen = run(confirm, named).memory
        val back = run(listOf(ScreenItem(text = "2개 선택"), doneButton), chosen)
        assertEquals(GuideStage.PICKER_DONE, back.result.stage)
        assertEquals(false, back.memory.confirmShown)
        assertEquals(false, back.result.canFinish)
    }

    @Test
    fun `이어서 있는 앨범에 넣으면 길게 누르고 더보기를 안내한다`() {
        val second = GuideMemory.start(Route.EXISTING_ALBUM)
        assertEquals(GuideStage.SELECT, stage(tabs(album = false), second))
        assertEquals(GuideStage.SELECT_MORE, stage(listOf(ScreenItem(text = "1개 선택"), bottomMore), second))
    }

    @Test
    fun `설명 글의 선택됨 표시도 읽는다`() {
        fun tab(name: String, on: Boolean) =
            ScreenItem(description = if (on) "$name, 선택됨, 탭 1/3" else "$name, 탭 2/3")
        assertEquals(GuideStage.SELECT, stage(listOf(tab("사진", true), tab("앨범", false)), existingRoute))
        assertEquals(GuideStage.PHOTO_TAB, stage(listOf(tab("사진", false), tab("앨범", true)), existingRoute))
    }

    private val nameDialog = listOf(
        ScreenItem(text = "앨범 만들기", area = Area(130, 1050, 500, 1130)),
        ScreenItem(text = "가족", editable = true, area = Area(80, 1160, 1000, 1260)),
        ScreenItem(text = "취소", area = Area(650, 1320, 780, 1400)),
        ScreenItem(text = "추가", area = Area(830, 1320, 960, 1400)),
    )

    @Test
    fun `이름 창에서는 추가를 가리키고 입력창은 가리지 않는다`() {
        val result = run(nameDialog).result
        assertEquals(listOf(nameDialog[3].area), result.targets)
        assertEquals(listOf(nameDialog[1].area), result.open)
    }

    @Test
    fun `키보드가 나오면 키보드도 가리지 않는다`() {
        val result = run(nameDialog, keyboard = Area(0, 1500, 1080, 2300)).result
        assertEquals(listOf(nameDialog[1].area, Area(0, 1500, 1080, 2400)), result.open)
    }

    @Test
    fun `방금 만든 앨범은 이름을 기억해 가리킨다`() {
        val made = run(nameDialog).memory
        assertEquals("가족", made.albumName)
        val chosen = run(copyMenu, made).memory
        val album = ScreenItem(text = "가족", area = Area(40, 400, 500, 800))
        val picking = run(listOf(ScreenItem(text = "앨범 선택"), album), chosen).result
        assertEquals(GuideResult(GuideStage.PICK_ALBUM, listOf(album.area), canFinish = true), picking)
        // 있는 앨범에 넣을 때는 어느 것을 고를지 모르므로 가리키지 않습니다.
        val existing = run(copyMenu, existingRoute).memory
        assertEquals(emptyList<Area>(), run(listOf(ScreenItem(text = "앨범 선택"), album), existing).result.targets)
    }
}
