package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.seeded
import io.kotest.property.Arb
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.triple
import io.kotest.property.checkAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// wait, then one surface shows a chapter or hides.
private val steps = Arb.list(
    Arb.triple(
        Arb.long(0L..5_000L),
        Arb.element("first", "second"),
        Arb.element(ChapterPath("/1"), ChapterPath("/2"), null)
    ),
    0..30
)

class ReadingDurationPropertyTest {
    @Test
    fun savedTime_equalsTimeWithAChapterOnScreen(): Unit = runBlocking {
        val _ = checkAll(seeded, steps) { events ->
            var now = 0L
            val screen = Screen()
            val saved = mutableListOf<Long>()
            val timer = ReadingDuration({ now }) { saved += it }
            for ((wait, surface, chapter) in events) {
                now += wait
                screen.pass(wait, surface, chapter)
                timer.setVisibleChapter(surface, chapter)
            }
            screen.owner?.let { timer.setVisibleChapter(it, null) }
            assertEquals(screen.shownMs, saved.sum())
            assertTrue(saved.all { it > 0 })
        }
    }

    // only a surface that shows a chapter can hide it again.
    private class Screen {
        var owner: String? = null
        var shownMs = 0L

        fun pass(waitMs: Long, surface: String, chapter: ChapterPath?) {
            if (owner != null) shownMs += waitMs
            if (chapter != null) {
                owner = surface
            } else if (owner == surface) {
                owner = null
            }
        }
    }
}
