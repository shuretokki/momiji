package io.github.shuretokki.sonnet.design

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable

/**
 * Add rows that keep their state when their order changes.
 *
 * @param rows What to show.
 * @param key Name for each row, unique in its list.
 * @param row How to draw one row.
 */
internal fun <T> LazyListScope.keyedItems(
    rows: List<T>,
    key: (T) -> Any,
    row: @Composable LazyItemScope.(T) -> Unit
) = items(rows, key) { row(it) }

/**
 * Add rows that also need their place in a list.
 *
 * @param rows What to show.
 * @param key Name for each row, unique in its list.
 * @param row How to draw one row at its place.
 */
internal fun <T> LazyListScope.keyedItemsIndexed(
    rows: List<T>,
    key: (Int, T) -> Any,
    row: @Composable LazyItemScope.(Int, T) -> Unit
) = itemsIndexed(rows, key) { i, value -> row(i, value) }

/**
 * Add grid tiles that keep their state when their order changes.
 *
 * @param tiles What to show.
 * @param key Name for each tile, unique in its grid.
 * @param wide Whether each tile fills a whole line.
 * @param tile How to draw one tile.
 */
internal fun <T> LazyGridScope.keyedItems(
    tiles: List<T>,
    key: (T) -> Any,
    wide: Boolean = false,
    tile: @Composable LazyGridItemScope.(T) -> Unit
) {
    val line: (LazyGridItemSpanScope.(T) -> GridItemSpan)? =
        if (wide) ({ GridItemSpan(maxLineSpan) }) else null
    items(tiles, key, line) { tile(it) }
}
