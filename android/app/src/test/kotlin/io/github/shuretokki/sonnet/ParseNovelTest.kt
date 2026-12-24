package io.github.shuretokki.sonnet

import io.github.shuretokki.sonnet.shared.NovelStatus
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParseNovelTest {
    private val fixture =
        File("../../shared/fixtures/novel.json").readText()

    @Test
    fun parseNovel_sharedFixture() {
        val novel = parseNovel(fixture).getOrThrow()
        assertEquals(NovelStatus.Completed, novel.status)
        assertEquals(
            listOf(true, false),
            novel.chapters.map { it.read }
        )
    }

    @Test
    fun parseNovel_unknownStatus() {
        val text = fixture.replace("\"completed\"", "\"lost\"")
        assertTrue(parseNovel(text).isFailure)
    }
}
