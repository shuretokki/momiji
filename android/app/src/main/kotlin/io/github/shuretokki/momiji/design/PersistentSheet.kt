package io.github.shuretokki.momiji.design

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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Keep a sheet over a page at peek, low, or full height.
 *
 * Drag a handle or group name to resize this sheet. Settings rows
 * scroll at its current height. Picking a group at peek height
 * raises this sheet.
 *
 * @param title Accessible name for this sheet's handle.
 * @param tabs Short group names in display order.
 * @param topInset Requested space in dp above this sheet at full
 *     height, capped at half its available height.
 * @param modifier Placement and insets for this sheet.
 * @param content Rows for a zero-based group index in [tabs].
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
    val bottom = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding()
    val scope = rememberCoroutineScope()
    var rowHeight by remember { mutableIntStateOf(0) } // px
    val h = with(LocalDensity.current) { rowHeight.toDp() }
    val peek = RowSize.touch + maxOf(RowSize.touch, h) + bottom
    val drag = Modifier.anchoredDraggable(
        state,
        Orientation.Vertical,
        flingBehavior = AnchoredDraggableDefaults.flingBehavior(
            state,
            animationSpec = spec
        )
    )
    Surface(
        modifier.widthIn(max = BottomSheetDefaults.SheetMaxWidth)
            .fillMaxWidth()
            .sheetHeight(state, topInset, peek),
        BottomSheetDefaults.ExpandedShape,
        MomijiTheme.colors.card
    ) {
        Column(Modifier.padding(bottom = bottom)) {
            val move = { stop: Stop ->
                val _ = scope.launch { state.animateTo(stop, spec) }
                true
            }
            SheetHandle(title, state.settledValue, drag, move)
            val words = drag.onSizeChanged { rowHeight = it.height }
            val raise = {
                if (state.targetValue == Stop.Peek) {
                    val _ = move(Stop.Low)
                }
            }
            SheetGroups(tabs, raise, words, content)
        }
    }
}

private enum class Stop { Full, Low, Peek }

/** Base space in dp for a handle and one row of group names. */
internal val sheetPeekHeight = RowSize.touch * 2

private const val LOW_SHARE = 0.4f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetHandle(
    title: String,
    stop: Stop,
    modifier: Modifier = Modifier,
    move: (Stop) -> Boolean
) = Column(
    modifier.fillMaxWidth().height(RowSize.touch)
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
