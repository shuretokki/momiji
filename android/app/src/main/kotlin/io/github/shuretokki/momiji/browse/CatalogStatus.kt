package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.plugin.PluginException
import io.github.shuretokki.momiji.source.LoadState

/**
 * Decide which footer and announcement fit a catalog's visible results.
 *
 * @param state Request status and titles visible after filtering.
 * @param paused Whether automatic paging paused with more pages possible.
 * @return Loading, error, or ready state. An empty catalog has no
 *     Load more action.
 */
internal fun catalogStatus(
    state: SourceState,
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

    is LoadState.Ready -> when {
        state.novels.isEmpty() -> CatalogStatus.Ready.Empty
        paused -> CatalogStatus.Ready.TitlesWithMore
        else -> CatalogStatus.Ready.Titles
    }
}

internal sealed interface CatalogStatus {
    data object Skeleton : CatalogStatus

    data object Loading : CatalogStatus

    data class Failure(val error: PluginException) : CatalogStatus

    enum class Ready(val showLoadMore: Boolean = false) :
        CatalogStatus {
        Titles,
        TitlesWithMore(showLoadMore = true),
        Empty
    }
}
