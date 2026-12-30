package io.github.shuretokki.momiji.reader.comic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.Spinner
import io.github.shuretokki.momiji.design.SpinnerSize
import io.github.shuretokki.momiji.design.SpokenStatus
import io.github.shuretokki.momiji.reader.ChapterBlock
import io.github.shuretokki.momiji.reader.ComicChapterLayout
import io.github.shuretokki.momiji.reader.PictureRetry
import kotlin.math.roundToInt

/**
 * Leave a gap after a comic page when another picture follows.
 *
 * @param block Picture to display.
 * @param listIndex Zero-based index used for loading and retry.
 * @param layout Page geometry and access to image loading state.
 * @param settings Comic display preferences.
 * @param next Following block, or null at a chapter ending.
 */
@Composable
internal fun TiledPicture(
    block: ChapterBlock.Picture,
    listIndex: Int,
    layout: ComicChapterLayout,
    settings: ComicSettings,
    next: ChapterBlock?
) {
    val pages = layout.pages
    val frame = ComicFrame(
        block,
        pages.readPictureSizes()[block.picture],
        pages.pageAt(listIndex),
        layout.zoom,
        settings.dimFraction
    )
    val gap = if (next is ChapterBlock.Picture && next.isComic) {
        settings.gapDp.dp
    } else {
        0.dp
    }
    val slot = Modifier.background(layout.background)
        .padding(bottom = gap)
    ComicPicture(
        frame,
        { pages.retry(listIndex) },
        layout.rememberPictureVisibility(listIndex),
        "comic-row-$listIndex",
        slot
    )
}

/**
 * Reserve a zoomed picture slot and draw pixels as they arrive.
 *
 * Show a spinner during loading or a retry button after failure.
 *
 * @param frame Picture, known dimensions, load state, and zoom.
 * @param onRetry Requests another load for this picture.
 * @param onPixelsVisible Reports whether decoded pixels are visible.
 * @param tag Tells device tests which list row holds this picture.
 * @param modifier Layout for this slot and its trailing gap.
 */
@Composable
private fun ComicPicture(
    frame: ComicFrame,
    onRetry: () -> Unit,
    onPixelsVisible: (Boolean) -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val image = frame.page?.image
    val tiles = image as? ComicImage
    val failed = tiles?.tileDecodeFailed == true
    val loading = frame.page == null ||
        (tiles?.hasDecodedAnyTile == false && !failed)
    val shown = frame.page?.shownImage
    val alt = frame.block.alt.ifBlank {
        stringResource(R.string.chapter_picture)
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val frac = frame.zoom.pageScale
        val w = maxWidth.value * frac
        val h = reservedComicHeight(w, frame.pictureSize).dp
        Box(
            Modifier.fillMaxWidth().heightIn(h, h)
                .clipToBounds()
                .semantics {
                    contentDescription = alt
                    testTag = tag
                    testTagsAsResourceId = true
                }
        ) {
            val fill = Modifier.matchParentSize()
            if (shown == null) {
                val panel = Modifier.align(Alignment.Center)
                    .fillMaxWidth(frac.coerceAtMost(1f)).heightIn(h, h)
                    .background(MomijiTheme.colors.raised)
                ComicPlaceholder(loading, onRetry, panel)
            } else {
                ComicPixels(
                    shown,
                    frame.zoom,
                    frame.shadeOpacity,
                    onPixelsVisible,
                    fill
                )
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
