package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.reader.comic.PICTURE_MIN_HEIGHT_DP
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Load a chapter image with a placeholder and an option to retry.
 *
 * Retry without reading a prior disk cache entry.
 *
 * @param block Picture source and optional accessibility text.
 * @param onSave Open a destination picker for a novel illustration.
 * @param modifier Layout for this image or its retry row.
 * @param onPixelsVisible Receives true when a loaded image is in view.
 */
@Composable
internal fun ChapterPicture(
    block: ChapterBlock.Picture,
    onSave: SavePicture,
    modifier: Modifier = Modifier,
    onPixelsVisible: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    var tries by remember(block) { mutableIntStateOf(0) }
    var error by remember(block, tries) { mutableStateOf(false) }
    var ready by remember(block, tries) { mutableStateOf(false) }
    if (error) {
        PictureRetry(onRetry = { tries++ }, modifier = modifier)
        return
    }
    val disk =
        if (tries == 0) CachePolicy.ENABLED else CachePolicy.WRITE_ONLY
    val req = remember(context, block, tries) {
        ImageRequest.Builder(context).data(block.picture)
            .diskCachePolicy(disk).build()
    }
    val fill = modifier.fillMaxWidth()
    val frame = when {
        !ready -> fill.heightIn(min = PICTURE_MIN_HEIGHT_DP.dp)
            .background(MomijiTheme.colors.raised)

        onPixelsVisible != null ->
            fill.loadedPictureBounds(onPixelsVisible)

        else -> fill
    }
    key(tries) {
        AsyncImage(
            model = req,
            contentDescription = block.alt.ifBlank {
                stringResource(R.string.chapter_picture)
            },
            modifier = if (ready && !block.isComic) {
                frame.savePicture(block.picture, onSave)
            } else {
                frame
            },
            contentScale = ContentScale.FillWidth,
            onSuccess = { ready = true },
            onError = { error = true }
        )
    }
}

@Composable
private fun Modifier.loadedPictureBounds(
    onPixelsVisible: (Boolean) -> Unit
): Modifier {
    DisposableEffect(onPixelsVisible) {
        onDispose { onPixelsVisible(false) }
    }
    return onGloballyPositioned {
        onPixelsVisible(!it.boundsInWindow().isEmpty)
    }
}

/**
 * Replace a failed image with an explanation and a retry button.
 *
 * @param onRetry Requests another load when a reader presses Retry.
 * @param modifier Layout for this replacement row.
 */
@Composable
internal fun PictureRetry(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth()
            .heightIn(min = PICTURE_MIN_HEIGHT_DP.dp),
        horizontalArrangement = Arrangement.spacedBy(
            Dimens.spaceSm,
            Alignment.CenterHorizontally
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            stringResource(R.string.chapter_picture_failed),
            color = MomijiTheme.colors.textSoft
        )
        MomijiButton(
            stringResource(R.string.retry),
            onRetry,
            look = ButtonLook.Quiet,
            size = ButtonSize.Compact
        )
    }
}
