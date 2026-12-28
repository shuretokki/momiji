package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.plugin.PluginException
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.source.LoadState

/**
 * Decide which footer and announcement fit a catalog's visible results.
 *
 * @param state Request status and titles visible after filtering.
 * @param picked Selected kind, or null for All.
 * @param paused Whether automatic paging paused with more pages possible.
 * @return Display state that keeps an empty filter quiet during paging.
 */
internal fun catalogStatus(
    state: SourceState,
    picked: TitleKind?,
    paused: Boolean
): CatalogStatus = when (val load = state.load) {
    LoadState.Loading -> if (state.page == 1 &&
        state.novels.isEmpty()
    ) {
        CatalogStatus.Skeleton
    } else {
        CatalogStatus.Loading
    }

    is LoadState.Failed -> CatalogStatus.Failure(load.error)

    is LoadState.Ready -> readyCatalogStatus(state, picked, paused)
}

private fun readyCatalogStatus(
    state: SourceState,
    picked: TitleKind?,
    paused: Boolean
): CatalogStatus.Ready {
    val hasTitles = state.novels.isNotEmpty()
    return when {
        hasTitles && paused -> CatalogStatus.Ready.TitlesWithMore
        hasTitles -> CatalogStatus.Ready.Titles
        picked == null -> CatalogStatus.Ready.Empty
        paused -> CatalogStatus.Ready.FilterEmptyWithMore
        state.ended -> CatalogStatus.Ready.FilterEmpty
        else -> CatalogStatus.Ready.Scanning
    }
}

internal sealed interface CatalogStatus {
    data object Skeleton : CatalogStatus

    data object Loading : CatalogStatus

    data class Failure(val error: PluginException) : CatalogStatus

    enum class Ready(
        val announceCount: Boolean = true,
        val showLoadMore: Boolean = false
    ) : CatalogStatus {
        Titles,
        TitlesWithMore(showLoadMore = true),
        Empty,
        Scanning(announceCount = false),
        FilterEmpty,
        FilterEmptyWithMore(showLoadMore = true)
    }
}
