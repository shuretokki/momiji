package io.github.shuretokki.momiji.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass.Initial
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.design.menuSpring
import io.github.shuretokki.momiji.design.pageMoveSpring
import io.github.shuretokki.momiji.reader.comic.ComicGestures
import io.github.shuretokki.momiji.source.LoadState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val PULL_LIMIT_DP = 150.dp

/**
 * Track a single touch beyond a chapter's scroll boundary.
 *
 * @param limitPx Positive distance in pixels that fills a ring.
 * @param scope Runs a return spring after release.
 * @param enabled Reports whether a chapter accepts a pull.
 * @param onThreshold Gives feedback once per touch when a ring first fills.
 * @param onPulled Opens a next chapter after a full pull and release.
 */
internal class PullState(
    private val limitPx: Float,
    private val scope: CoroutineScope,
    private val enabled: () -> Boolean,
    private val onThreshold: () -> Unit,
    private val onPulled: () -> Unit
) : NestedScrollConnection {
    private var pulledPx by mutableFloatStateOf(0f)
    private var returnPx by mutableFloatStateOf(0f)
    private var settling: Job? = null
    private var ticked = false
    private var released = false
    private var touching = false

    val motionEnabled
        get() = scope.coroutineContext[MotionDurationScale]
            ?.scaleFactor != 0f

    /**
     * Report visible ring progress from zero to one, including during return.
     */
    val share get() = ((pulledPx + returnPx) / limitPx).coerceIn(0f, 1f)

    val isFull get() = pulledPx >= limitPx

    val offsetPx: Float
        get() {
            if (!motionEnabled) return 0f
            val dist = pulledPx + returnPx // px
            return -dist / (1f + dist / limitPx)
        }

    /** Clear any previous pull before a new touch can fill a ring. */
    fun startTouch() {
        cancelTouch()
        touching = true
    }

    /** Record a finger lift before Compose dispatches its fling. */
    fun releaseTouch() {
        released = touching
        touching = false
    }

    /** Clear readiness and return a ring to rest. */
    fun cancelTouch() {
        touching = false
        released = false
        ticked = false
        val dist = pulledPx // px
        pulledPx = 0f
        if (dist == 0f || !motionEnabled) return

        returnPx = dist
        settling = scope.launch {
            animate(dist, 0f, animationSpec = menuSpring) { v, _ ->
                returnPx = v
            }
        }
    }

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        if (source != NestedScrollSource.UserInput || !enabled()) {
            return Offset.Zero
        }
        val back = available.y.coerceIn(0f, pulledPx)
        pulledPx -= back
        return Offset(0f, back)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ): Offset {
        val drag = touching && source == NestedScrollSource.UserInput
        if (available.y >= 0f || !drag || !enabled()) {
            return Offset.Zero
        }
        settling?.cancel()
        returnPx = 0f
        pulledPx -= available.y
        if (isFull && !ticked) {
            ticked = true
            onThreshold()
        }
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val open = released && isFull && enabled()
        val moved = pulledPx > 0f
        cancelTouch()
        if (open) onPulled()
        return if (moved) Velocity(0f, available.y) else Velocity.Zero
    }
}

/**
 * Keep pull progress until a chapter or its display density changes.
 *
 * @param text Chapter content and action after a full pull.
 * @param ending Selected chapter ending.
 * @param gestures Comic gesture state that reports zoom.
 * @return Pull state in Pull mode when a next chapter exists, or null.
 */
@Composable
internal fun rememberPull(
    text: ReadingText,
    ending: ChapterEnding,
    gestures: ComicGestures
): PullState? {
    if (ending != ChapterEnding.Pull || text.state.ways.next == null) {
        return null
    }
    val path = text.strip.chapters.first().path
    val limit = with(LocalDensity.current) { PULL_LIMIT_DP.toPx() }
    val scope = rememberCoroutineScope()
    val view by rememberUpdatedState(text)
    val comic by rememberUpdatedState(gestures)
    val touch by rememberUpdatedState(LocalHapticFeedback.current)
    return remember(path, limit) {
        PullState(
            limit,
            scope,
            {
                val zoom = view.canZoomPictures && comic.zoom.enlarged
                view.active && !zoom
            },
            {
                touch.performHapticFeedback(
                    HapticFeedbackType.SegmentTick
                )
            },
            { view.onPull() }
        )
    }
}

/**
 * Track pulls while leaving touch events available to scrolling and zoom.
 *
 * @param pull Progress and page offset for this chapter.
 * @return Modifier that observes touch and moves a list during a pull.
 */
internal fun Modifier.chapterPull(pull: PullState): Modifier =
    pointerInput(pull) {
        try {
            awaitEachGesture { trackChapterPull(pull) }
        } finally {
            pull.cancelTouch()
        }
    }.nestedScroll(pull).graphicsLayer {
        translationY = pull.offsetPx
    }

private suspend fun AwaitPointerEventScope.trackChapterPull(
    pull: PullState
) {
    val _ = awaitFirstDown(false, Initial)
    pull.startTouch()
    var event: PointerEvent
    do {
        event = awaitPointerEvent(Initial)
        if (event.changes.size > 1) pull.cancelTouch()
    } while (event.changes.any { it.pressed })
    val touch = event.changes.singleOrNull()
    if (touch?.changedToUp() == true) {
        pull.releaseTouch()
    } else {
        pull.cancelTouch()
    }
}

/**
 * Bring a ready chapter into view from below after a full pull.
 *
 * @param slide Whether a completed pull requested this chapter.
 * @return Modifier with vertical motion if requested and enabled.
 */
@Composable
internal fun Modifier.pullArrival(slide: Boolean): Modifier {
    val ctx = rememberCoroutineScope().coroutineContext
    if (!slide ||
        ctx[MotionDurationScale]?.scaleFactor == 0f
    ) {
        return this
    }

    val rise = remember { Animatable(1f) }
    LaunchedEffect(rise) {
        val _ = rise.animateTo(0f, pageMoveSpring)
    }
    return graphicsLayer { translationY = size.height * rise.value }
}

/**
 * Identify a pull destination across chapter and list loading.
 *
 * @param state Reader state before advancing.
 */
internal class PullAdvance(state: ReaderState) {
    private val from = state.opened
    private val next = state.neighbour(1)?.path
    private val nextPage = state.openPage.page + 1

    /**
     * Check if a requested chapter is ready to enter.
     *
     * @param state Reader state to check.
     * @return True if loaded content belongs to this request.
     */
    fun matches(state: ReaderState): Boolean =
        state.blocks is LoadState.Ready && leadsTo(state)

    /**
     * Check if navigation moved elsewhere or failed.
     *
     * @param state Reader state to check.
     * @return True if this request can no longer lead to an arrival.
     */
    fun expired(state: ReaderState): Boolean = when {
        state.blocks is LoadState.Failed -> true

        state.opened != from -> !leadsTo(state)

        next != null || state.list.page != nextPage -> false

        else -> when (val load = state.listLoad) {
            is LoadState.Failed -> true
            is LoadState.Ready -> load.value.chapters.isEmpty()
            LoadState.Loading -> false
        }
    }

    private fun leadsTo(state: ReaderState): Boolean =
        if (next != null) {
            state.opened == next
        } else {
            state.openPage.page == nextPage &&
                state.opened ==
                state.openPage.chapters.firstOrNull()?.path
        }
}
