package io.github.shuretokki.momiji.browse

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.source.LoadState
import kotlinx.coroutines.flow.first

private const val ITEMS_AHEAD = 9
private const val MAX_FILTERED_PAGE_REQUESTS = 3

/**
 * Check whether to request a page near a grid's end.
 *
 * A format filter can request pages before any title matches.
 *
 * @param count Number of visible titles that match this filter.
 * @param last Index of last on-screen grid item, or zero if absent.
 * @param picked Selected kind, or null for All.
 * @param requests Automatic requests since visible title count changed.
 * @return True within prefetch range and below any filter request limit.
 */
internal fun mayLoadAhead(
    count: Int,
    last: Int,
    picked: TitleKind?,
    requests: Int
) = (count > 0 || picked != null) && last + ITEMS_AHEAD >= count &&
    (picked == null || requests < MAX_FILTERED_PAGE_REQUESTS)

/**
 * Request catalog pages near a grid's end and track when to pause.
 *
 * Reset its request count when a query, kind, or match count changes.
 *
 * @param grid Grid that displays matching titles.
 * @param state Catalog snapshot with visible titles and load state.
 * @param picked Selected kind, or null for All.
 * @param onLoad Action that requests another page.
 * @return True when automatic paging pauses and manual paging can run.
 */
@Composable
internal fun rememberPagingPaused(
    grid: LazyGridState,
    state: SourceState,
    picked: TitleKind?,
    onLoad: () -> Unit
): Boolean {
    val load by rememberUpdatedState(onLoad)
    val count = state.novels.size
    var requests by remember(state.query, picked, count) {
        mutableIntStateOf(0)
    }
    val paused = picked != null &&
        requests >= MAX_FILTERED_PAGE_REQUESTS
    val ready = state.load is LoadState.Ready && !state.ended
    LaunchedEffect(
        grid,
        state.query,
        state.page,
        count,
        picked,
        ready
    ) {
        if (!ready || paused) return@LaunchedEffect
        val _ = snapshotFlow {
            val last = grid.layoutInfo.visibleItemsInfo.lastOrNull()
            mayLoadAhead(count, last?.index ?: 0, picked, requests)
        }.first { it }
        if (picked != null) requests++
        load()
    }
    return ready && paused
}
