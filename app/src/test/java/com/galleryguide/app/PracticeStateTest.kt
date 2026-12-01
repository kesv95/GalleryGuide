package com.galleryguide.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PracticeStateTest {
    private val start = PracticeState()
    private val choosing = start.longPressPhoto(1).pressMore()
    private val target = choosing.chooseTransfer(Transfer.COPY)
    private val naming = target.pressPlus().chooseAlbumKind()

    @Test
    fun `앨범을 정하지 않고 사진 고르기부터 시작한다`() {
        assertEquals(Step.SELECT_PHOTOS, start.step)
        assertNull(start.back())
    }

    @Test
    fun `첫 사진은 길게 누르고 다음 사진은 짧게 눌러도 된다`() {
        val short = start.tapPhoto(2)
        assertEquals(LONG_PRESS_MESSAGE, short.message)
        val two = short.longPressPhoto(2).tapPhoto(3)
        assertEquals(setOf(2, 3), two.selected)
        assertEquals(MORE_GUIDE, two.message)
    }

    @Test
    fun `사진을 고르지 않으면 더보기로 넘어갈 수 없다`() {
        val state = start.longPressPhoto(2).tapPhoto(2).pressMore()
        assertEquals(Step.SELECT_PHOTOS, state.step)
        assertEquals(NO_PHOTO_MESSAGE, state.message)
    }

    @Test
    fun `있는 앨범을 고르면 바로 끝난다`() {
        Transfer.entries.forEach { choice ->
            val done = choosing.chooseTransfer(choice).chooseTarget("여행")
            assertEquals(Step.DONE, done.step)
            assertEquals("여행", done.albumName)
            assertEquals(choice, done.transfer)
            assertEquals(false, done.creating)
        }
    }

    @Test
    fun `더하기로 새 앨범을 만들면 이름을 정하는 즉시 끝난다`() {
        val done = naming.typeName(" 손주 ").confirmName()
        assertEquals(Step.DONE, done.step)
        assertEquals("손주", done.albumName)
        assertEquals(setOf(1), done.selected)
        assertEquals(Transfer.COPY, done.transfer)
        assertEquals(true, done.creating)
    }

    @Test
    fun `빈 이름으로는 넘어갈 수 없고 길이는 제한한다`() {
        assertEquals(EMPTY_NAME_MESSAGE, naming.typeName("   ").confirmName().message)
        assertEquals(MAX_NAME_LENGTH, naming.typeName("가".repeat(50)).albumName.length)
    }

    @Test
    fun `잘못 누르면 단계는 그대로이고 도움말이 나온다`() {
        val state = start.pressPlus()
        assertEquals(Step.SELECT_PHOTOS, state.step)
        assertEquals(WRONG_TAP_MESSAGE, state.message)
        assertEquals(2, state.wrongTap().hintCount)
    }

    @Test
    fun `이전으로 가면 고른 사진은 남고 새 앨범 만들기는 취소된다`() {
        val back = naming.typeName("손주").back()!!.back()!!
        assertEquals(Step.CHOOSE_TARGET, back.step)
        assertEquals(false, back.creating)
        assertEquals("", back.albumName)
        assertEquals(Transfer.COPY, back.transfer)
        val toPhotos = back.back()!!.back()!!
        assertEquals(setOf(1), toPhotos.selected)
        assertNull(toPhotos.transfer)
    }
}
