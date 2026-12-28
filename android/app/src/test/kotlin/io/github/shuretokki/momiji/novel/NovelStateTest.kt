package io.github.shuretokki.momiji.novel

import io.github.shuretokki.momiji.chapters.chapterEdge
import io.github.shuretokki.momiji.chapters.chapterStart
import io.github.shuretokki.momiji.content.cleanChapters
import io.github.shuretokki.momiji.content.cleanNovel
import io.github.shuretokki.momiji.content.releaseDate
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.routes.NovelPage
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NovelStateTest {
    @Test
    fun kind_usesShelfFallbackUntilDetailsDeclareAFormat() {
        val key = SourceKey("https://list.example", "src")
        val path = NovelPath("/title")
        val state = NovelState(
            NovelPage(key, path, "Title", null),
            "Source",
            website = null,
            sourceKind = TitleKind.Comic
        )
        val novel = SourceNovel("Title", path)
        assertEquals(TitleKind.Comic, state.kind)
        assertEquals(TitleKind.Comic, state.copy(novel = novel).kind)
        val row = NovelRecord(
            NovelKey(key, path),
            "Title",
            "Source",
            learnedKind = TitleKind.Novel
        )
        assertEquals(TitleKind.Novel, state.copy(record = row).kind)
        val known = novel.copy(kind = TitleKind.Novel)
        assertEquals(TitleKind.Novel, state.copy(novel = known).kind)
    }

    @Test
    fun releaseDate_keepsTextItCannotRead() {
        fun date(text: String) =
            releaseDate(text, ZoneOffset.UTC, Locale.US)
        assertEquals("Oct 28, 2018", date("2018-10-28T21:34:43Z"))
        assertEquals("2 days ago", date("2 days ago"))
    }

    @Test
    fun chapterJumps_countRowsAndHeaders() {
        assertEquals(0 to 3, chapterStart(1) to chapterStart(5))
        assertEquals(0, chapterEdge(10, false, false))
        assertEquals(9, chapterEdge(10, false, true))
        assertEquals(9, chapterEdge(10, true, false))
        assertEquals(0, chapterEdge(10, true, true))
        assertEquals(0, chapterEdge(0, false, true))
    }

    @Test
    fun pageOf_findsFirstChapterFromLaterListPage() {
        val first = ChapterLink("One", ChapterPath("/1"))
        val later = ChapterLink("Ninety", ChapterPath("/90"))
        val key = SourceKey("https://list.example", "a")
        val state = NovelState(
            NovelPage(key, NovelPath("/novel"), "Novel", null),
            "Source",
            website = null,
            page = 4,
            chapters = listOf(later)
        )
        assertEquals(1, state.pageOf(first))
        assertEquals(4, state.pageOf(later))
    }

    @Test
    fun cleanNovel_dropsUnknownStatus() {
        fun status(text: String) =
            SourceNovel("n", NovelPath("p"), status = text)
                .cleanNovel().status
        assertNull(status("Unknown"))
        assertEquals("Ongoing", status("Ongoing"))
    }

    @Test
    fun cleanChapters_numbersBlankNames() {
        val links =
            listOf(
                ChapterLink("One", ChapterPath("/1")),
                ChapterLink(" ", ChapterPath("/2"))
            )
        assertEquals(
            listOf("One", "#2"),
            links.cleanChapters().map { it.name }
        )
    }
}
