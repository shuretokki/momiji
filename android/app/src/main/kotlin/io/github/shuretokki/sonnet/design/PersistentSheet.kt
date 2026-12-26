package io.github.shuretokki.sonnet.design

import androidx.compose.animation.core.AnimationSpec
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class Stop { Full, Half, Peek }

@OptIn(ExperimentalMaterial3Api::class)
internal val sheetPeekHeight: Dp
    @Composable
    @ReadOnlyComposable
    get() = BottomSheetDefaults.SheetPeekHeight +
        with(LocalDensity.current) {
            MaterialTheme.typography.titleMedium.lineHeight.toDp()
        }

/**
 * Keep a sheet open at one of three heights over a page.
 *
 * @param title Name beside its handle.
 * @param topInset Space above it at its full height.
 * @param content Rows that scroll inside it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersistentSheet(
    title: String,
    topInset: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = remember { AnchoredDraggableState(Stop.Half) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fling = AnchoredDraggableDefaults.flingBehavior(
        state,
        animationSpec = spec
    )
    val scroll = remember(state, spec) { SheetScroll(state, spec) }
    val peek = sheetPeekHeight
    val bottom = WindowInsets.navigationBars.asPaddingValues()
        .calculateBottomPadding()
    val scope = rememberCoroutineScope()
    Surface(
        modifier.widthIn(max = BottomSheetDefaults.SheetMaxWidth)
            .fillMaxWidth()
            .sheetHeight(state, topInset, peek + bottom)
            .nestedScroll(scroll)
            .anchoredDraggable(
                state,
                Orientation.Vertical,
                flingBehavior = fling
            ),
        BottomSheetDefaults.ExpandedShape,
        SonnetTheme.colors.card
    ) {
        Column {
            SheetHandle(title, peek, state.settledValue) { stop ->
                val _ = scope.launch { state.animateTo(stop, spec) }
                true
            }
            Column(
                Modifier.verticalScroll(rememberScrollState())
                    .padding(horizontal = Dimens.spaceMd)
                    .padding(bottom = bottom)
            ) { content() }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SheetHandle(
    title: String,
    height: Dp,
    stop: Stop,
    move: (Stop) -> Boolean
) = Column(
    Modifier.fillMaxWidth().height(height)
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
    Text(
        title,
        Modifier.semantics { heading() },
        color = SonnetTheme.colors.text,
        style = SonnetTheme.text.name
    )
}

private fun Modifier.sheetHeight(
    state: AnchoredDraggableState<Stop>,
    top: Dp,
    peek: Dp
) = layout { m, c ->
    val full = c.maxHeight.toFloat()
    val open = top.toPx().coerceAtMost(full / 2)
    val peekY = (full - peek.toPx()).coerceAtLeast((full + open) / 2)
    val half = (full / 2).takeIf { it > open && it < peekY }
        ?: (open + peekY) / 2
    val stops = DraggableAnchors {
        Stop.Full at open
        Stop.Half at half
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

private class SheetScroll(
    private val state: AnchoredDraggableState<Stop>,
    private val spec: AnimationSpec<Float>
) : NestedScrollConnection {
    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource
    ) = if (available.y < 0f) drag(available, source) else Offset.Zero

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource
    ) = drag(available, source)

    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity
    ): Velocity {
        state.settle(spec)
        return Velocity.Zero
    }

    private fun drag(delta: Offset, source: NestedScrollSource) =
        if (source == NestedScrollSource.UserInput) {
            Offset(0f, state.dispatchRawDelta(delta.y))
        } else {
            Offset.Zero
        }
}
