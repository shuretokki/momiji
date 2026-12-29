package io.github.shuretokki.momiji.home

import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.healthTestPlugin
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.routes.NovelPage
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeReadingTest {
    @Test
    fun coverBehindBar_switchesForegroundAsCoverScrollsPastStrip() {
        assertTrue(coverBehindBar(400, 0, 80))
        assertTrue(coverBehindBar(400, -319, 80))
        assertFalse(coverBehindBar(400, -320, 80))
        assertFalse(coverBehindBar(400, -400, 80))
    }

    @Test
    fun coverBehindBar_usesWhiteAtRestForShortCovers() {
        assertTrue(coverBehindBar(40, 0, 80))
        assertFalse(coverBehindBar(40, -1, 80))
    }

    @Test
    fun homeCoverPage_keepsFeaturedOriginAfterRestore() {
        val novel = record(1, TitleKind.Novel).copy(cover = "cover.jpg")
        val page = novel.homeCoverPage()
        val saved = Json.decodeFromString<NovelPage>(
            Json.encodeToString(page)
        )

        assertTrue(saved.fromHomeCover)
        assertEquals(novel.cover, saved.cover)
        assertEquals(novel.key.path, saved.path)
    }

    @Test
    fun homeCoverPage_defaultsForMissingArtworkAndOrdinaryRoutes() {
        val novel = record(1, TitleKind.Novel)
        assertFalse(novel.homeCoverPage().fromHomeCover)
        val blank = novel.copy(cover = " ").homeCoverPage()
        assertFalse(blank.fromHomeCover)

        val page = novel.copy(cover = "cover.jpg").page()
        val json = Json.encodeToString(page)
        assertFalse(json.contains("fromHomeCover"))
        val saved = Json.decodeFromString<NovelPage>(json)
        assertFalse(saved.fromHomeCover)
    }

    @Test
    fun latestHomeTitle_usesLastReadWithinKind() {
        val novel = record(1, TitleKind.Novel).copy(pinned = true)
        val comic = record(2, TitleKind.Comic)
        val newer = record(3, TitleKind.Novel)
        val saved = record(4, TitleKind.Comic).copy(place = null)
        val shelf = NovelShelf(listOf(comic, novel, saved, newer))

        assertEquals(newer, shelf.latestHomeTitle(null))
        assertEquals(newer, shelf.latestHomeTitle(TitleKind.Novel))
        assertEquals(comic, shelf.latestHomeTitle(TitleKind.Comic))
    }

    @Test
    fun latestHomeTitle_keepsUndeclaredNovelAndOmitsSample() {
        val known = record(1, TitleKind.Novel)
        val peek =
            known.copy(place = known.place?.copy(sample = true))
        val unknown = record(2, null)
        val shelf = NovelShelf(listOf(peek, unknown))

        assertEquals(unknown, shelf.latestHomeTitle(TitleKind.Novel))
        assertNull(shelf.latestHomeTitle(TitleKind.Comic))
        assertEquals(unknown, shelf.latestHomeTitle(null))
        assertNull(NovelShelf().latestHomeTitle(null))
    }

    @Test
    fun jumpBackTitles_limitsDistinctMatchingRecordsInShelfOrder() {
        val novels = (1..8).map { record(it, TitleKind.Novel) }
        val first = novels.first().copy(pinned = true)
        val hero = novels.last()
        val comic = record(9, TitleKind.Comic)
        val shelf = NovelShelf(listOf(first, comic) + novels)

        assertEquals(
            listOf(first) + novels.subList(2, 7).reversed(),
            shelf.jumpBackTitles(0, hero, TitleKind.Novel)
        )
        assertEquals(
            listOf(comic),
            shelf.jumpBackTitles(
                0,
                hero,
                TitleKind.Comic
            )
        )
    }

    @Test
    fun forKind_filtersRecordsAndSuggestionsUsingKnownFormats() {
        val plugin = healthTestPlugin
        val comic = record(1, TitleKind.Comic).copy(
            key = NovelKey(plugin.source, NovelPath("comic"))
        )
        val novel = record(2, TitleKind.Novel)
        val link = NovelLink(comic.name, comic.key.path)
        val other =
            NovelLink(novel.name, novel.key.path, kind = novel.kind)
        val pick = Offer(plugin, link)
        val state = HomeState(
            NovelShelf(listOf(novel, comic)),
            Suggestions(
                listOf(Offer(plugin, other), pick),
                listOf(Popular(plugin, listOf(other, link)))
            ),
            today = 0,
            step = null,
            offers = Offers(),
            updates = emptyList()
        )
        val shown = state.forKind(TitleKind.Comic)

        val want = pick.copy(link = link.copy(kind = TitleKind.Comic))
        assertEquals(
            want,
            state.forKind(null).suggestions.mixed.last()
        )
        assertEquals(listOf(comic), shown.shelf.novels)
        assertEquals(listOf(want), shown.suggestions.mixed)
        assertEquals(
            listOf(link.copy(kind = TitleKind.Comic)),
            shown.suggestions.rails.single().novels
        )
    }

    @Test
    fun forKind_keepsLinksFromAnUndeclaredPluginUnderNovels() {
        val plugin = healthTestPlugin
        val link = NovelLink("Novel", NovelPath("/novel"))
        val state = HomeState(
            NovelShelf(),
            Suggestions(
                listOf(Offer(plugin, link)),
                listOf(Popular(plugin, listOf(link)))
            ),
            today = 0,
            step = null,
            offers = Offers(),
            updates = emptyList()
        )
        val want = link.copy(kind = TitleKind.Novel)
        for (pick in listOf(null, TitleKind.Novel)) {
            val picks = state.forKind(pick).suggestions
            assertEquals(want, picks.mixed.single().link)
            assertEquals(want, picks.rails.single().novels.single())
        }
    }

    private fun record(n: Int, kind: TitleKind?) = NovelRecord(
        NovelKey(SourceKey("", "sample"), NovelPath("title-$n")),
        "Title $n",
        "Sample",
        saved = true,
        place = ReadingPlace(ChapterPath("chapter-1"), "Chapter 1", 1),
        readAtMs = n.toLong(),
        saidKind = kind
    )
}
