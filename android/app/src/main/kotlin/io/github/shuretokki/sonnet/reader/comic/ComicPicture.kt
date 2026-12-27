package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.Spinner
import io.github.shuretokki.sonnet.design.SpinnerSize
import io.github.shuretokki.sonnet.design.SpokenStatus
import io.github.shuretokki.sonnet.reader.PictureRetry
import kotlin.math.roundToInt

/**
 * Reserve a zoomed picture slot and draw pixels as they arrive.
 *
 * Show a spinner during loading or a retry button after failure.
 *
 * @param frame Picture, known dimensions, load state, and zoom.
 * @param onRetry Requests another load for this picture.
 */
@Composable
internal fun ComicPicture(frame: ComicFrame, onRetry: () -> Unit) {
    val image = frame.page?.image
    val tiles = image as? ComicImage
    val failed = tiles?.tileDecodeFailed == true
    val loading = frame.page == null ||
        (tiles?.hasDecodedAnyTile == false && !failed)
    val shown = frame.page?.shownImage
    val alt = frame.block.alt.ifBlank {
        stringResource(R.string.chapter_picture)
    }
    val bg = if (shown != null) {
        SonnetTheme.colors.page
    } else {
        SonnetTheme.colors.raised
    }
    BoxWithConstraints(Modifier.fillMaxWidth().background(bg)) {
        val w = maxWidth.value * frame.zoom.scale
        val h = reservedComicHeight(w, frame.pictureSize).dp
        Box(
            Modifier.fillMaxWidth().heightIn(h, h)
                .clipToBounds()
                .semantics { contentDescription = alt }
        ) {
            val fill = Modifier.matchParentSize()
            if (shown == null) {
                ComicPlaceholder(loading, onRetry, fill)
            } else {
                ComicPixels(shown, frame.zoom, fill)
            }
        }
    }
}

@Composable
private fun ComicPlaceholder(
    loading: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier.onGloballyPositioned {
            val rect = it.boundsInWindow()
            visible = rect.translate(-it.positionInWindow())
        },
        contentAlignment = Alignment.TopCenter
    ) {
        if (loading) {
            val size = SpinnerSize.Page
            val pos = Modifier.centerInVisibleBounds(size.width) {
                visible
            }
            Box(pos) {
                Spinner(Modifier.clearAndSetSemantics { }, size)
                SpokenStatus(stringResource(R.string.button_working))
            }
        } else {
            val h = PICTURE_MIN_HEIGHT_DP.dp
            val center = Modifier.centerInVisibleBounds(h) { visible }
            PictureRetry(onRetry, center)
        }
    }
}

private fun Modifier.centerInVisibleBounds(
    height: Dp,
    bounds: () -> Rect
) = offset {
    val rect = bounds()
    val spare = (rect.height - height.toPx()) / 2
    IntOffset(0, (rect.top + spare.coerceAtLeast(0f)).roundToInt())
}
