package io.github.shuretokki.momiji.novel

import androidx.compose.animation.EnterExitState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelRevealTest {
    @Test
    fun allPartsDisappearAtCoverReturnEndpoint() {
        val end = revealTarget(EnterExitState.PostExit, opening = false)
        for (part in Reveal.entries) {
            assertEquals(0f, part.opacity(end))
        }
    }

    @Test
    fun returningFromAChapterDoesNotReplayTitleEntrance() {
        assertEquals(1f, revealTarget(EnterExitState.PreEnter, false))
        assertEquals(0f, revealTarget(EnterExitState.PreEnter, true))
    }

    @Test
    fun partsStayOrderedAndLandAtFullOpacity() {
        for (part in Reveal.entries) {
            assertEquals(0f, part.opacity(-0.1f))
            assertEquals(1f, part.opacity(1f))
            assertEquals(1f, part.opacity(1.1f))
        }
        for (step in 0..100) {
            val levels = Reveal.entries.map { it.opacity(step / 100f) }
            assertTrue(levels.zipWithNext().all { (a, b) -> a >= b })
        }
    }
}
