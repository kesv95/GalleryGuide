package com.galleryguide.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PracticeStateTest {
    private val naming = PracticeState().openAlbumTab().pressPlus().chooseAlbum()
    private val picking = naming.typeName("가족").confirmName().openPhotoTab()
    private val confirming = picking.pickPhoto(1).pressDone()

    private val existing = PracticeState.start(Route.EXISTING_ALBUM)
    private val choosing = existing.longPressPhoto(1).pressMore()

    @Test
    fun `새 앨범은 사진을 누르고 완료한 뒤 복사나 이동을 고른다`() {
        Transfer.entries.forEach { choice ->
            val done = confirming.confirmTransfer(choice)
            assertEquals(Step.DONE, done.step)
            assertEquals("가족", done.albumName)
            assertEquals(setOf(1), done.selected)
            assertEquals(choice, done.transfer)
        }
    }

    @Test
    fun `사진을 고르지 않으면 완료할 수 없다`() {
        val state = picking.pickPhoto(2).pickPhoto(2).pressDone()
        assertEquals(Step.PICK_AND_DONE, state.step)
        assertEquals(PICK_FIRST_MESSAGE, state.message)
    }

    @Test
    fun `잘못 누르면 단계는 그대로이고 도움말이 나온다`() {
        val state = PracticeState().pressPlus()
        assertEquals(Step.OPEN_ALBUM_TAB, state.step)
        assertEquals(WRONG_TAP_MESSAGE, state.message)
        assertEquals(2, state.wrongTap().hintCount)
    }

    @Test
    fun `빈 이름으로는 넘어갈 수 없다`() {
        val state = naming.typeName("   ").confirmName()
        assertEquals(Step.ENTER_NAME, state.step)
        assertEquals(EMPTY_NAME_MESSAGE, state.message)
    }

    @Test
    fun `이름은 앞뒤 공백을 지우고 길이를 제한한다`() {
        assertEquals("여행", naming.typeName(" 여행 ").confirmName().albumName)
        assertEquals(MAX_NAME_LENGTH, naming.typeName("가".repeat(50)).albumName.length)
    }

    @Test
    fun `있는 앨범에 넣기는 사진 고르기부터 시작한다`() {
        assertEquals(Step.SELECT_PHOTOS, existing.step)
        assertNull(existing.back())
        val done = choosing.chooseTransfer(Transfer.MOVE).chooseTarget("여행")
        assertEquals(Step.DONE, done.step)
        assertEquals("여행", done.albumName)
    }

    @Test
    fun `있는 앨범의 첫 사진은 길게 눌러야 한다`() {
        val short = existing.tapPhoto(2)
        assertEquals(emptySet<Int>(), short.selected)
        assertEquals(LONG_PRESS_MESSAGE, short.message)
        assertEquals(setOf(2, 3), short.longPressPhoto(2).tapPhoto(3).selected)
    }

    @Test
    fun `사진을 고르지 않으면 더보기로 넘어갈 수 없다`() {
        val state = existing.longPressPhoto(2).tapPhoto(2).pressMore()
        assertEquals(Step.SELECT_PHOTOS, state.step)
        assertEquals(NO_PHOTO_MESSAGE, state.message)
    }

    @Test
    fun `이전 단계로 돌아갈 수 있고 첫 단계에서는 나간다`() {
        assertNull(PracticeState().back())
        assertEquals(Step.CHOOSE_ALBUM, naming.back()!!.step)
        assertEquals(setOf(1), confirming.back()!!.selected)
        assertEquals(emptySet<Int>(), confirming.back()!!.back()!!.selected)
        val target = choosing.chooseTransfer(Transfer.COPY)
        assertNull(target.back()!!.transfer)
        assertEquals(Transfer.COPY, target.chooseTarget("꽃").back()!!.transfer)
    }
}
