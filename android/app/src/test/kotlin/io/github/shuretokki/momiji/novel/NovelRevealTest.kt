package io.github.shuretokki.momiji.novel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelRevealTest {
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
