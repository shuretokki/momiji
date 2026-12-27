package io.github.shuretokki.sonnet.navigation

import io.github.shuretokki.sonnet.library.ShelfKind
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.routes.NovelPage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverMovesTest {
    private val source = SourceKey("https://example.test", "source")
    private val novel =
        NovelPage(source, NovelPath("/novel"), "Novel", null)
    private val history = ShelfPage(ShelfKind.History)

    @Test
    fun allowed_onlyAroundNovelPage() {
        val moves = CoverMoves(Library)
        moves.show(history)
        assertFalse(moves.allowed())
        moves.show(novel)
        assertTrue(moves.allowed())
        moves.show(history)
        assertTrue(moves.allowed())
        moves.show(Library)
        assertFalse(moves.allowed())
    }

    @Test
    fun allowed_staysWhenPageRepeats() {
        val moves = CoverMoves(Library)
        moves.show(novel)
        moves.show(novel)
        assertTrue(moves.allowed())
    }
}
