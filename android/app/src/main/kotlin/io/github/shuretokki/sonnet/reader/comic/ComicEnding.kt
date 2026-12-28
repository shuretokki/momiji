package io.github.shuretokki.sonnet.reader.comic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.design.PictureFade
import io.github.shuretokki.sonnet.design.shapeHeight
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val COMIC_GLOW_HEIGHT_DP = 180.dp
private const val COMIC_SURFACE_ALPHA = 0.8f
internal val comicEndSurface = Color.Black.copy(
    alpha = COMIC_SURFACE_ALPHA
)

/**
 * Draw chapter end controls over a fade from a final comic picture.
 *
 * @param edge Reflected image edge, or null to omit its fade.
 * @param zoom Fit width and scale. Enlarged pictures hide this fade.
 * @param shadeOpacity Opacity of black shading, from 0 to 1.
 * @param content Chapter ending controls to show above this surface.
 */
@Composable
internal fun ComicEnding(
    edge: ImageBitmap?,
    zoom: ComicZoom,
    shadeOpacity: Float,
    content: @Composable () -> Unit
) = Box(Modifier.fillMaxWidth().heightIn(min = COMIC_GLOW_HEIGHT_DP)) {
    PictureFade(
        edge,
        Modifier.align(Alignment.TopCenter)
            .fillMaxWidth(zoom.widthFraction)
            .shaded(shadeOpacity)
            .shapeHeight(COMIC_GLOW_HEIGHT_DP),
        visible = !zoom.enlarged
    )
    content()
}

private fun Modifier.shaded(opacity: Float) = if (opacity > 0f) {
    val shade = Color.Black.copy(alpha = opacity)
    graphicsLayer {
        colorFilter = ColorFilter.tint(shade, BlendMode.SrcAtop)
    }
} else {
    this
}

/**
 * Sample a displayed comic picture once per completed load attempt.
 *
 * @param pages Supplies a picture and its load attempt by list index.
 * @param pictureIndex Zero-based index of a final picture, or null
 *     when this ending has no comic picture.
 * @param io Dispatcher for off-screen image sampling work.
 * @return Reflected edge, or null while a picture or sample is missing
 *     or sampling produces no bitmap.
 */
@Composable
internal fun rememberComicEdge(
    pages: ComicPages,
    pictureIndex: Int?,
    io: CoroutineDispatcher = Dispatchers.IO
): ImageBitmap? {
    val page = pictureIndex?.let(pages.pageAt)
    val image = page?.shownImage
    var edge by remember(pages, pictureIndex) {
        mutableStateOf<EndingEdge?>(null)
    }
    val saved = page?.let { p ->
        edge?.takeIf { it.entry == p.entry && it.attempt == p.attempt }
    }
    LaunchedEffect(page, image) {
        if (page != null && image != null && saved == null) {
            val bmp = withContext(io) { image.sampleComicEdge() }
            edge = EndingEdge(page.entry, page.attempt, bmp)
        }
    }
    return saved?.bitmap?.takeIf { image != null }
}

private data class EndingEdge(
    val entry: ComicEntry,
    val attempt: Int,
    val bitmap: ImageBitmap?
)
