package io.github.shuretokki.sonnet.chapters

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetDivider
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.pickRow
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Offer fast scrolling for lists longer than [FAST_SCROLL_THRESHOLD].
 *
 * Show a thumb during scrolling and briefly after scrolling stops.
 * While a reader drags, show a target chapter name.
 *
 * @param chapters Visible chapters in display order.
 * @param state Scroll position and top bar height for this list.
 */
@Composable
internal fun BoxScope.ChapterThumb(
    chapters: ChapterLinks,
    state: ChapterBrowserState
) {
    if (chapters.links.size <= FAST_SCROLL_THRESHOLD) return
    val pos = remember(chapters.links, state) {
        ThumbPosition(state, chapters)
    }
    val busy = pos.busy
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(busy) {
        if (!busy && shown) delay(THUMB_LINGER_MS)
        shown = busy
    }
    if (!busy && !shown) return
    val color = SonnetTheme.colors.action
    val top = with(LocalDensity.current) { state.barHeightPx.toDp() }
    BoxWithConstraints(
        Modifier.align(Alignment.CenterEnd).fillMaxHeight()
            .padding(top = top).navigationBarsPadding()
            .width(THUMB_SIZE)
    ) {
        val span = with(LocalDensity.current) {
            (maxHeight - THUMB_SIZE).toPx().coerceAtLeast(0f)
        }
        Box(
            Modifier.offset {
                IntOffset(0, pos.offset(span).roundToInt())
            }
                .size(THUMB_SIZE).drawThumb(color)
                .dragThumb(pos, span)
        )
    }
    pos.label?.let { ThumbLabel(it) }
}

private const val FAST_SCROLL_THRESHOLD = 50
private const val THUMB_LINGER_MS = 700L
private val THUMB_SIZE = 48.dp

private class ThumbPosition(
    private val state: ChapterBrowserState,
    private val chapters: ChapterLinks
) {
    private var dragIndex by mutableIntStateOf(-1)
    private val scroll = state.scroll
    private val lastIndex get() = chapters.links.lastIndex
    val label get() = chapters.links.getOrNull(dragIndex)?.name
    val busy get() = scroll.isScrollInProgress || dragIndex >= 0

    fun offset(span: Float) = span * row() / lastIndex

    private fun row(): Int = when {
        dragIndex >= 0 -> dragIndex

        !scroll.canScrollForward -> lastIndex

        else -> (scroll.firstVisibleItemIndex - state.firstRow)
            .coerceIn(0, lastIndex)
    }

    fun move(share: Float) {
        dragIndex = (share * lastIndex).roundToInt()
        state.showChapter(dragIndex)
    }

    fun release() {
        dragIndex = -1
    }
}

private fun Modifier.drawThumb(color: Color) = drawBehind {
    val w = Dimens.spaceSm.toPx()
    val rtl = layoutDirection == LayoutDirection.Rtl
    val x = if (rtl) 0f else size.width - w
    val bar = Size(w, size.height)
    drawRoundRect(color, Offset(x, 0f), bar, CornerRadius(w / 2))
}

private const val THUMB_TICK_INTERVAL_MS = 75L

@Composable
@ReadOnlyComposable
private fun Modifier.dragThumb(
    pos: ThumbPosition,
    span: Float,
    haptic: HapticFeedback = LocalHapticFeedback.current
) = pointerInput(pos, span, haptic) {
    if (span == 0f) return@pointerInput
    var y = 0f
    var due = 0L
    detectVerticalDragGestures(
        onDragStart = { y = pos.offset(span) },
        onDragEnd = pos::release,
        onDragCancel = pos::release
    ) { e, dy ->
        y += dy
        val prior = pos.label
        pos.move((y / span).coerceIn(0f, 1f))
        if (pos.label != prior && e.uptimeMillis >= due) {
            due = e.uptimeMillis + THUMB_TICK_INTERVAL_MS
            haptic.performHapticFeedback(
                HapticFeedbackType.SegmentFrequentTick
            )
        }
    }
}

@Composable
private fun BoxScope.ThumbLabel(name: String) = Text(
    name,
    Modifier.align(Alignment.CenterEnd).padding(end = THUMB_SIZE)
        .background(SonnetTheme.colors.raised, SonnetTheme.shapes.small)
        .padding(Dimens.spaceSm),
    color = SonnetTheme.colors.text,
    maxLines = 2,
    overflow = TextOverflow.Ellipsis,
    style = SonnetTheme.text.name
)

internal val MIN_CHAPTER_HEIGHT_DP = 64.dp

/**
 * Show a chapter as a button with its reading status.
 *
 * @param link Chapter name and optional release date to display.
 * @param status Reading state used for text and accessibility.
 * @param active Whether to highlight and mark this row as selected.
 * @param onOpen Action when a reader selects this chapter.
 * @param modifier Layout for this button.
 */
@Composable
internal fun ChapterRow(
    link: ChapterLink,
    status: ChapterStatus,
    active: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tone = SonnetTheme.colors
    val label = when (status) {
        ChapterStatus.Unread -> null

        ChapterStatus.Read -> stringResource(R.string.chapter_read)

        ChapterStatus.Reading -> stringResource(
            R.string.chapter_reading
        )
    }
    Column(
        modifier.fillMaxWidth().heightIn(min = MIN_CHAPTER_HEIGHT_DP)
            .background(if (active) tone.raised else Color.Transparent)
            .pickRow(active, Role.Button, onOpen)
            .semantics {
                if (label != null) stateDescription = label
            }
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        Arrangement.Center
    ) {
        Text(
            link.name,
            color = when (status) {
                ChapterStatus.Unread -> tone.text
                ChapterStatus.Read -> tone.textSoft
                ChapterStatus.Reading -> tone.action
            },
            style = SonnetTheme.text.name,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        ChapterNote(link.releaseTime, status == ChapterStatus.Reading)
    }
    SonnetDivider(color = tone.raised)
}

@Composable
private fun ChapterNote(date: String?, reading: Boolean) {
    val time = date?.takeIf(String::isNotBlank)
    val note = when {
        !reading -> time ?: return
        time == null -> stringResource(R.string.chapter_reading)
        else -> stringResource(R.string.chapter_reading_date, time)
    }
    val a11y = if (reading) {
        Modifier.clearAndSetSemantics {
            if (time != null) text = AnnotatedString(time)
        }
    } else {
        Modifier
    }
    Text(
        note,
        a11y,
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.note
    )
}

internal enum class ChapterStatus {
    Unread,
    Read,
    Reading
}
