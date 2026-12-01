package com.galleryguide.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeechNameTest {
    @Test
    fun `문장 부호와 여분의 공백을 지운다`() {
        assertEquals("우리 가족", spokenAlbumName(listOf("  우리   가족. ")))
    }

    @Test
    fun `비어 있는 후보는 건너뛴다`() {
        assertEquals("여행", spokenAlbumName(listOf(" ", "여행")))
    }

    @Test
    fun `결과가 없으면 null`() {
        assertNull(spokenAlbumName(null))
        assertNull(spokenAlbumName(emptyList()))
        assertNull(spokenAlbumName(listOf(" . ")))
    }

    @Test
    fun `긴 이름은 길이를 제한한다`() {
        assertEquals(MAX_NAME_LENGTH, spokenAlbumName(listOf("가".repeat(40)))!!.length)
    }
}
