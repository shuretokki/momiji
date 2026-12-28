package io.github.shuretokki.momiji.navigation

import io.github.shuretokki.momiji.appearance.NavigationStyle
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitBarTest {
    @Test
    fun navigationStyle_enablesContinueOnlyForSplit() {
        assertEquals(
            listOf(NavigationStyle.Split),
            NavigationStyle.entries.filter { it.hasContinue }
        )
    }

    @Test
    fun showContinue_requiresHistoryOnEveryTab() {
        for (tab in listOf(Home, Browse, Library, Search)) {
            assertFalse(showContinue(tab, false, hasHistory = false))
        }
    }

    @Test
    fun showContinue_hidesOnlyOnHomeWithItsCardVisible() {
        assertFalse(showContinue(Home, true, hasHistory = true))
        assertTrue(showContinue(Home, false, hasHistory = true))
        for (tab in listOf(Browse, Library, Search)) {
            assertTrue(showContinue(tab, true, hasHistory = true))
        }
    }

    @Test
    fun continueTitles_picksFiveLatestReadingPlaces() {
        val src = SourceKey("https://example.org/list", "source")
        val history = (1L..6L).map { at ->
            NovelRecord(
                NovelKey(src, NovelPath("/$at")),
                "Title $at",
                "Source",
                place = ReadingPlace(ChapterPath("/1"), "Chapter 1", 1),
                readAtMs = at,
                pinned = at == 1L
            )
        }
        val novel = history.first().copy(place = null, readAtMs = 7)
        val shelf = NovelShelf(listOf(novel) + history)
        assertEquals(history.reversed().take(5), shelf.continueTitles())
        assertEquals(
            emptyList<NovelRecord>(),
            NovelShelf().continueTitles()
        )
    }
}
