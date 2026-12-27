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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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

@Composable
internal fun ComicEnding(
    edge: ImageBitmap?,
    zoomed: Boolean,
    content: @Composable () -> Unit
) = Box(Modifier.fillMaxWidth().heightIn(min = COMIC_GLOW_HEIGHT_DP)) {
    PictureFade(
        edge,
        Modifier.fillMaxWidth().shapeHeight(COMIC_GLOW_HEIGHT_DP),
        visible = !zoomed
    )
    content()
}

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
