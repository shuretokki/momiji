package io.github.shuretokki.momiji.design

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState

/**
 * Track how far a lazy list has scrolled past its first item's top.
 *
 * @return Offset in pixels, or positive infinity past item zero.
 */
internal fun LazyListState.headerOffset() =
    headerOffset(firstVisibleItemIndex, firstVisibleItemScrollOffset)

/**
 * Track how far a lazy grid has scrolled past its first item's top.
 *
 * @return Offset in pixels, or positive infinity past item zero.
 */
internal fun LazyGridState.headerOffset() =
    headerOffset(firstVisibleItemIndex, firstVisibleItemScrollOffset)

private fun headerOffset(index: Int, offset: Int) =
    if (index == 0) offset.toFloat() else Float.POSITIVE_INFINITY
