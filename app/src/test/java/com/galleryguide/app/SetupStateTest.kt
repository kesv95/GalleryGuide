package com.galleryguide.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SetupStateTest {
    @Test
    fun `두 따라 하기 모두 순서대로 누르면 끝난다`() {
        SetupPath.entries.forEach { path ->
            val done = path.steps.fold(SetupState(path)) { state, step -> state.tap(step) }
            assertNull(done.step)
            assertEquals(path.readyMessage, done.message)
        }
    }

    @Test
    fun `다른 곳을 누르면 단계는 그대로이고 도움말이 나온다`() {
        val state = SetupState().tap(SetupStep.ALLOW)
        assertEquals(SetupStep.INSTALLED_APPS, state.step)
        assertEquals(SETUP_WRONG_TAP_MESSAGE, state.message)
        assertEquals(2, state.wrongTap().hintCount)
    }

    @Test
    fun `이전으로 돌아가고 첫 단계에서는 처음 설명으로 간다`() {
        assertNull(SetupState().back())
        assertEquals(SetupStep.INSTALLED_APPS, SetupState().tap(SetupStep.INSTALLED_APPS).back()!!.step)
    }
}
