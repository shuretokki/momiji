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
            catalogStatus(state, comic, false)
        )
        assertEquals(
            CatalogStatus.Loading,
            catalogStatus(state.copy(page = 2), comic, false)
        )
        assertEquals(
            CatalogStatus.Failure(err),
            catalogStatus(fail, comic, false)
        )
    }

    @Test
    fun catalogStatus_keepsAnEmptyFilterQuietWhileScanning() {
        val scan = catalogStatus(ready, comic, false)
        check(scan is CatalogStatus.Ready)
        assertEquals(CatalogStatus.Ready.Scanning, scan)
        assertFalse(scan.announceCount)
        assertFalse(scan.showLoadMore)
    }

    @Test
    fun catalogStatus_distinguishesEmptyPausedAndEndedCatalogs() {
        val ended = ready.copy(ended = true)
        assertEquals(
            CatalogStatus.Ready.Empty,
            catalogStatus(ended, null, false)
        )
        assertEquals(
            CatalogStatus.Ready.FilterEmpty,
            catalogStatus(ended, comic, false)
        )
        val pause = catalogStatus(ready, comic, true)
        check(pause is CatalogStatus.Ready)
        assertEquals(CatalogStatus.Ready.FilterEmptyWithMore, pause)
        assertTrue(pause.announceCount)
        assertTrue(pause.showLoadMore)
    }

    @Test
    fun catalogStatus_keepsMatchesWhenPagingPausesOrEnds() {
        val link = NovelLink("Comic", NovelPath("/comic"), kind = comic)
        val done = ready.copy(novels = listOf(link), ended = true)
        assertEquals(
            CatalogStatus.Ready.Titles,
            catalogStatus(done, comic, false)
        )
        assertEquals(
            CatalogStatus.Ready.TitlesWithMore,
            catalogStatus(done.copy(ended = false), comic, true)
        )
    }
}
