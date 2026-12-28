package io.github.shuretokki.momiji.design

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable

/**
 * Add rows that keep their state when their order changes.
 *
 * @param rows What to show.
 * @param key Stable, unique key for each row that Android can save.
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
 * @param key Stable, unique key for each row that Android can save.
 *     Receives a zero-based index and its row.
 * @param row Draws each row from its zero-based index and its data.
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
 * @param key Stable, unique key for each tile that Android can save.
 * @param tile How to draw one tile.
 */
internal fun <T> LazyGridScope.keyedItems(
    tiles: List<T>,
    key: (T) -> Any,
    tile: @Composable LazyGridItemScope.(T) -> Unit
) = items(tiles, key) { tile(it) }
