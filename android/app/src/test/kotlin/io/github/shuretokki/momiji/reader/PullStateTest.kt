package io.github.shuretokki.momiji.reader

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.source.LoadState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PullStateTest {
    @Test
    fun pull_growsResistanceAndLeavesRemainingReverseScroll() =
        runBlocking {
            val pull = PullFixture(this).pull
            pull.startTouch()
            assertEquals(Offset(0f, -50f), pull.drag(-50f))
            val first = -pull.offsetPx
            val _ = pull.drag(-50f)
            val more = -pull.offsetPx - first
            assertTrue(more > 0f && more < first)
            assertEquals(2f / 3f, pull.share, 0f)

            val back = pull.onPreScroll(
                Offset(25f, 120f),
                NestedScrollSource.UserInput
            )
            assertEquals(Offset(0f, 100f), back)
            assertEquals(0f, pull.share, 0f)
        }

    @Test
    fun release_ticksOncePerGestureAndOpensOnlyWhileFull() =
        runBlocking {
            val drag =
                PullFixture(
                    CoroutineScope(coroutineContext + StillMotion)
                )
            val pull = drag.pull
            pull.startTouch()
            val _ = pull.drag(-150f)
            assertTrue(pull.isFull)
            val _ =
                pull.onPreScroll(
                    Offset(0f, 1f),
                    NestedScrollSource.UserInput
                )
            assertFalse(pull.isFull)
            val _ = pull.drag(-1f)
            assertTrue(pull.isFull)
            assertEquals(1, drag.ticks)
            assertEquals(0f, pull.offsetPx, 0f)

            pull.releaseTouch()
            val _ = pull.onPreFling(Velocity.Zero)
            val _ = pull.onPreFling(Velocity.Zero)
            assertEquals(1, drag.opens)

            pull.startTouch()
            val _ = pull.drag(-150f)
            val _ =
                pull.onPreScroll(
                    Offset(0f, 1f),
                    NestedScrollSource.UserInput
                )
            pull.releaseTouch()
            val _ = pull.onPreFling(Velocity.Zero)
            assertEquals(2, drag.ticks)
            assertEquals(1, drag.opens)
            assertEquals(0f, pull.share, 0f)
        }

    @Test
    fun release_ignoresDisabledSideEffectAndCancelledInput() =
        runBlocking {
            val drag =
                PullFixture(
                    CoroutineScope(coroutineContext + StillMotion)
                )
            val pull = drag.pull
            pull.startTouch()
            drag.enabled = false
            assertEquals(Offset.Zero, pull.drag(-150f))
            drag.enabled = true
            val used = pull.onPostScroll(
                Offset.Zero,
                Offset(0f, -150f),
                NestedScrollSource.SideEffect
            )
            assertEquals(Offset.Zero, used)

            val _ = pull.drag(-150f)
            pull.cancelTouch()
            pull.releaseTouch()
            val _ = pull.onPreFling(Velocity.Zero)
            pull.startTouch()
            val _ = pull.drag(-150f)
            val _ = pull.onPreFling(Velocity.Zero)
            assertEquals(0, drag.opens)
            assertEquals(0f, pull.share, 0f)
        }

    @Test(timeout = 5000)
    fun release_springsPageAndRingBackFromPartialProgress() =
        runBlocking {
            val clock = BroadcastFrameClock()
            val drag =
                PullFixture(CoroutineScope(coroutineContext + clock))
            val pull = drag.pull
            pull.startTouch()
            val _ = pull.drag(-75f)
            val start = pull.offsetPx
            pull.releaseTouch()
            val _ = pull.onPreFling(Velocity.Zero)
            assertEquals(0.5f, pull.share, 0f)
            assertEquals(start, pull.offsetPx, 0f)

            yield()
            clock.sendFrame(0)
            yield()
            clock.sendFrame(32_000_000)
            yield()
            assertTrue(pull.share > 0f && pull.share < 0.5f)
            assertTrue(pull.offsetPx > start && pull.offsetPx < 0f)
            clock.sendFrame(1_000_000_000)
            yield()
            assertEquals(0f, pull.share, 0f)
            assertEquals(0f, pull.offsetPx, 0f)
            assertEquals(0, drag.opens)
        }

    @Test
    fun advance_matchesOnlyReadyNextChapterAcrossListPages() {
        val one = ChapterPath("/1")
        val two = ChapterPath("/2")
        val three = ChapterPath("/3")
        val page = ChapterList(1, 2, listOf(ChapterLink("One", one)))
        val from = ReaderState(
            "Source",
            one,
            page,
            blocks = LoadState.Ready(emptyList())
        )
        val pull = PullAdvance(from)
        val next = ChapterList(
            2,
            2,
            listOf(ChapterLink("Two", two), ChapterLink("Three", three))
        )
        val shown = from.copy(path = two, opened = two, openPage = next)
        assertFalse(pull.matches(from))
        assertFalse(
            pull.matches(shown.copy(blocks = LoadState.Loading))
        )
        assertTrue(pull.matches(shown))
        assertTrue(
            pull.expired(shown.copy(path = three, opened = three))
        )
    }

    private class PullFixture(scope: CoroutineScope) {
        var enabled = true
        var ticks = 0
        var opens = 0
        val pull = PullState(150f, scope, { enabled }, { ticks++ }) {
            opens++
        }
    }

    private object StillMotion : MotionDurationScale {
        override val scaleFactor = 0f
    }

    private fun PullState.drag(y: Float): Offset = onPostScroll(
        Offset.Zero,
        Offset(0f, y),
        NestedScrollSource.UserInput
    )
}
