package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SiteFailed
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.source.LoadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogStatusTest {
    private val state = SourceState(
        "Catalog",
        SourceKey("https://example.test", "src")
    )
    private val ready = state.copy(load = LoadState.Ready(Unit))
    private val comic = TitleKind.Comic

    @Test
    fun catalogStatus_distinguishesLoadingAndFailure() {
        val err = SiteFailed("Offline")
        val fail = state.copy(load = LoadState.Failed(err))
        assertEquals(
            CatalogStatus.Skeleton,
            catalogStatus(state, paused = false)
        )
        assertEquals(
            CatalogStatus.Loading,
            catalogStatus(state.copy(page = 2), paused = false)
        )
        assertEquals(
            CatalogStatus.Failure(err),
            catalogStatus(fail, paused = false)
        )
    }

    @Test
    fun catalogStatus_hidesLoadMoreWithoutVisibleTitles() {
        for (ended in listOf(false, true)) {
            val empty =
                catalogStatus(ready.copy(ended = ended), !ended)
            check(empty is CatalogStatus.Ready)
            assertEquals(CatalogStatus.Ready.Empty, empty)
            assertFalse(empty.showLoadMore)
        }
    }

    @Test
    fun catalogStatus_keepsMatchesWhenPagingPausesOrEnds() {
        val link = NovelLink("Comic", NovelPath("/comic"), kind = comic)
        val done = ready.copy(novels = listOf(link), ended = true)
        assertEquals(
            CatalogStatus.Ready.Titles,
            catalogStatus(done, paused = false)
        )
        val more = catalogStatus(done.copy(ended = false), true)
        check(more is CatalogStatus.Ready)
        assertEquals(CatalogStatus.Ready.TitlesWithMore, more)
        assertTrue(more.showLoadMore)
    }
}
