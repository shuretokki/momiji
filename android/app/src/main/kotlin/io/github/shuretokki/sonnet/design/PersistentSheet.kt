package io.github.shuretokki.sonnet.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private const val LOW_SHARE = 0.4f

private enum class Stop { Full, Low, Peek }

/** Height that shows a handle and names of groups. */
internal val sheetPeekHeight = RowSize.touch * 2

/**
 * Keep a sheet open at one of three heights over a page.
 *
 * Only its handle moves it. Rows scroll while its height stays, which
 * keeps a page behind it in view.
 *
 * @param title Name that a screen reader gives its handle.
 * @param tabs Short names of its groups, in order.
 * @param topInset Space above it at its full height.
 * @param content Rows of one group. It receives an index in [tabs].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersistentSheet(
    title: String,
    tabs: Array<String>,
    topInset: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (Int) -> Unit
) {
    val state = remember { AnchoredDraggableState(Stop.Low) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fling = AnchoredDraggableDefaults
        .flingBehavior(state, animationSpec = spec)
    val bottom = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding()
    val scope = rememberCoroutineScope()
    Surface(
        modifier.widthIn(max = BottomSheetDefaults.SheetMaxWidth)
            .fillMaxWidth()
            .sheetHeight(state, topInset, sheetPeekHeight + bottom),
        BottomSheetDefaults.ExpandedShape,
        SonnetTheme.colors.card
    ) {
        Column {
            val move = { stop: Stop ->
                val _ = scope.launch { state.animateTo(stop, spec) }
                true
            }
            SheetHandle(
                title,
                state.settledValue,
                Modifier.height(RowSize.touch).anchoredDraggable(
                    state,
                    Orientation.Vertical,
                    flingBehavior = fling
                ),
                move
            )
            val open = {
                if (state.settledValue == Stop.Peek) {
                    val _ = move(Stop.Low)
                }
            }
            SheetGroups(tabs, bottom, open, content)
        }
    }
}

@Composable
private fun SheetGroups(
    tabs: Array<String>,
    bottom: Dp,
    onPick: () -> Unit,
    content: @Composable (Int) -> Unit
) {
    var picked by rememberSaveable { mutableIntStateOf(0) }
    WordTabs(
        tabs,
        picked,
        Modifier.padding(horizontal = Dimens.spaceMd)
    ) {
        picked = it
        onPick()
    }
    AnimatedContent(
        picked,
        transitionSpec = {
            fadeIn(menuFadeSpring) togetherWith fadeOut(menuFadeSpring)
        }
    ) { group ->
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.spaceMd)
                .padding(top = Dimens.spaceSm, bottom = bottom)
        ) { content(group) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetHandle(
    title: String,
    stop: Stop,
    modifier: Modifier = Modifier,
    move: (Stop) -> Boolean
) = Column(
    modifier.fillMaxWidth()
        .focusRing()
        .onKeyEvent {
            if (it.type == KeyEventType.KeyUp &&
                (it.key == Key.Enter || it.key == Key.Spacebar)
            ) {
                val next = Stop.entries.getOrNull(stop.ordinal - 1)
                move(next ?: Stop.Peek)
            } else {
                false
            }
        }
        .focusable()
        .semantics(mergeDescendants = true) {
            heading()
            contentDescription = title
            Stop.entries.getOrNull(stop.ordinal - 1)?.let { next ->
                expand { move(next) }
            }
            Stop.entries.getOrNull(stop.ordinal + 1)?.let { next ->
                collapse { move(next) }
            }
        },
    horizontalAlignment = Alignment.CenterHorizontally
) {
    BottomSheetDefaults.DragHandle()
}

private fun Modifier.sheetHeight(
    state: AnchoredDraggableState<Stop>,
    top: Dp,
    peek: Dp
) = layout { m, c ->
    val full = c.maxHeight.toFloat()
    val open = top.toPx().coerceAtMost(full / 2)
    val peekY = (full - peek.toPx()).coerceAtLeast((full + open) / 2)
    val low = (full * (1 - LOW_SHARE))
        .takeIf { it > open && it < peekY } ?: (open + peekY) / 2
    val stops = DraggableAnchors {
        Stop.Full at open
        Stop.Low at low
        Stop.Peek at peekY
    }
    state.updateAnchors(stops, state.targetValue)
    val h = (full - state.requireOffset()).roundToInt()
        .coerceIn(0, c.maxHeight)
    val child = m.measure(
        c.copy(minHeight = h, maxHeight = h)
    )
    layout(child.width, h) { child.placeRelative(0, 0) }
}
