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
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.shared.Dimens
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val FAST_SCROLL_THRESHOLD = 50
private const val THUMB_LINGER_MS = 700L
private val THUMB_SIZE = 48.dp
private val MIN_CHAPTER_HEIGHT_DP = 64.dp

private class ThumbPosition(
    private val state: ChapterBrowserState,
    val lastIndex: Int
) {
    var dragIndex by mutableIntStateOf(-1)
        private set
    private val scroll = state.scroll
    val busy get() = scroll.isScrollInProgress || dragIndex >= 0

    fun row(): Int = when {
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

@Composable
internal fun BoxScope.ChapterThumb(
    chapters: ChapterLinks,
    state: ChapterBrowserState
) {
    if (chapters.links.size <= FAST_SCROLL_THRESHOLD) return
    val pos = remember(chapters, state) {
        ThumbPosition(state, chapters.links.lastIndex)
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
                val y = span * pos.row() / pos.lastIndex
                IntOffset(0, y.roundToInt())
            }
                .size(THUMB_SIZE).drawThumb(color)
                .dragThumb(chapters, pos, span)
        )
    }
    chapters.links.getOrNull(pos.dragIndex)?.let { ThumbLabel(it.name) }
}

private fun Modifier.drawThumb(color: Color) = drawBehind {
    val w = Dimens.spaceSm.toPx()
    val rtl = layoutDirection == LayoutDirection.Rtl
    val x = if (rtl) 0f else size.width - w
    drawRoundRect(
        color,
        Offset(x, 0f),
        Size(w, size.height),
        CornerRadius(w / 2)
    )
}

private fun Modifier.dragThumb(
    chapters: ChapterLinks,
    pos: ThumbPosition,
    span: Float
) = pointerInput(chapters, pos, span) {
    if (span == 0f) return@pointerInput
    var y = 0f
    detectVerticalDragGestures(
        onDragStart = { y = span * pos.row() / pos.lastIndex },
        onDragEnd = pos::release,
        onDragCancel = pos::release
    ) { _, dy ->
        y += dy
        pos.move((y / span).coerceIn(0f, 1f))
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
    style = SonnetTheme.text.body
)

@Composable
internal fun ChapterRow(
    link: ChapterLink,
    active: Boolean,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit
) {
    val tone = SonnetTheme.colors
    Column(
        modifier.fillMaxWidth().heightIn(min = MIN_CHAPTER_HEIGHT_DP)
            .background(if (active) tone.raised else Color.Transparent)
            .selectable(active, role = Role.Button, onClick = onOpen)
            .padding(Dimens.spaceMd, Dimens.spaceSm),
        Arrangement.Center
    ) {
        Text(
            link.name,
            color = tone.text,
            style = SonnetTheme.text.body,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        link.releaseTime?.takeIf(String::isNotBlank)?.let { time ->
            Text(
                time,
                color = tone.textSoft,
                style = SonnetTheme.text.note
            )
        }
    }
    HorizontalDivider(color = tone.raised)
}
