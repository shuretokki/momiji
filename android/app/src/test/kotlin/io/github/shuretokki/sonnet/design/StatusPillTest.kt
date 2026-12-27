package io.github.shuretokki.sonnet.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusPillTest {
    @Test
    fun announcement_speaksCheckingAndResults() {
        val pull = PillStatus("Pull", PillMark.Pull { 0.5f })
        assertEquals("", pull.announcement)
        val marks = listOf(
            PillMark.Busy,
            PillMark.Found,
            PillMark.Failed,
            PillMark.Quiet
        )
        for (mark in marks) {
            val pill = PillStatus("Status", mark)
            assertEquals("Status", pill.announcement)
        }
    }

    @Test
    fun pull_resistsCapsAndTicksOnceBeforeRefresh() = runBlocking {
        val limit = 56f
        var ticks = 0
        var calls = 0
        val pull = PullRefresh(
            limit,
            this,
            { calls == 0 },
            { ticks++ }
        ) {
            calls++
        }
        val touch = NestedScrollSource.UserInput
        val down = Offset(0f, limit)
        val _ = pull.onPostScroll(Offset.Zero, down, touch)
        assertEquals(0.5f, pull.share, 0f)
        val _ = pull.onPostScroll(Offset.Zero, down * 2f, touch)
        assertEquals(limit, pull.offset, 0f)
        val _ = pull.onPreScroll(-down, touch)
        val _ = pull.onPostScroll(Offset.Zero, down, touch)
        assertEquals(1, ticks)
        val _ = pull.onPreFling(Velocity.Zero)
        val moved = pull.onPostScroll(Offset.Zero, down, touch)
        assertEquals(Offset.Zero, moved)
        assertEquals(1, calls)
        coroutineContext.cancelChildren()
    }
}
