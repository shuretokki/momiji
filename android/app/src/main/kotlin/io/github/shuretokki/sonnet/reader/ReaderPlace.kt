package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce

private const val KEEP_DELAY_MS = 300L

/** Start a chapter at its top, or where reading stopped. */
@Composable
internal fun rememberPlace(state: ReaderState) =
    rememberSaveable(state.opened, saver = LazyListState.Saver) {
        val at = state.start?.takeIf { it.path == state.opened }
        LazyListState(at?.item ?: 0, at?.offsetPx ?: 0)
    }

@OptIn(FlowPreview::class)
@Composable
internal fun KeepPlace(
    state: ReaderState,
    place: LazyListState,
    actions: ReaderActions
) {
    val strip = state.strip ?: return
    if (state.title.isEmpty()) return
    val keep = {
        actions.keepPlace(
            strip.spot(place.firstVisibleItemIndex),
            place.firstVisibleItemScrollOffset
        )
    }
    LaunchedEffect(place, state.title, strip) {
        snapshotFlow {
            place.firstVisibleItemIndex to
                place.firstVisibleItemScrollOffset
        }.debounce(KEEP_DELAY_MS).collect { keep() }
    }
    // leaving right after a scroll would miss that delayed save.
    LifecycleResumeEffect(place, state.title, strip) {
        onPauseOrDispose { keep() }
    }
}
