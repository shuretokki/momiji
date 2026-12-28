package io.github.shuretokki.momiji.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.plugin.ChapterPath

private val PULL_LIMIT = 150.dp

/**
 * Count how far a finger pulls past a list's end.
 *
 * @param limitPx Positive distance in pixels that fills a ring.
 * @param onPulled Action after a finger lets go of a full ring.
 */
internal class PullState(
    private val limitPx: Float,
    private val onPulled: () -> Unit
) : NestedScrollConnection {
    private var pulledPx by mutableFloatStateOf(0f)

    /** How full a ring is, from 0 to 1. */
    val share get() = (pulledPx / limitPx).coerceIn(0f, 1f)

    val isFull get() = share == 1f

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        val back = available.y.coerceIn(0f, pulledPx)
        pulledPx -= back
        return Offset(0f, back)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        val past = available.y < 0f
        if (!past || source != NestedScrollSource.UserInput) {
            return Offset.Zero
        }
        pulledPx -= available.y
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val full = isFull
        pulledPx = 0f
        if (full) onPulled()
        return Velocity.Zero
    }
}

/**
 * Track progress toward opening another chapter with a pull.
 *
 * @param path Chapter whose pull progress resets on a change.
 * @param onPull Action when a release follows a full pull.
 * @return Pull state with its distance limit set for display density.
 */
@Composable
internal fun rememberPull(
    path: ChapterPath,
    onPull: () -> Unit
): PullState {
    val limit = with(LocalDensity.current) { PULL_LIMIT.toPx() }
    val action by rememberUpdatedState(onPull)
    return remember(path, limit) { PullState(limit) { action() } }
}
