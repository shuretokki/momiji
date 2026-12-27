package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.reader.comic.PICTURE_MIN_HEIGHT_DP
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Load a chapter image with a placeholder and an option to retry.
 *
 * Retry without reading a prior disk cache entry.
 *
 * @param block Picture source and optional accessibility text.
 * @param modifier Layout for this image or its retry row.
 */
@Composable
internal fun ChapterPicture(
    block: ChapterBlock.Picture,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tries by remember(block) { mutableIntStateOf(0) }
    var error by remember(block, tries) { mutableStateOf(false) }
    var ready by remember(block, tries) { mutableStateOf(false) }
    val disk = if (tries == 0) {
        CachePolicy.ENABLED
    } else {
        CachePolicy.WRITE_ONLY
    }
    val req = remember(context, block, tries) {
        ImageRequest.Builder(context).data(block.picture)
            .diskCachePolicy(disk).build()
    }
    if (error) {
        PictureRetry(onRetry = { tries++ }, modifier = modifier)
    } else {
        val fill = modifier.fillMaxWidth()
        val frame = if (ready) {
            fill
        } else {
            fill.heightIn(min = PICTURE_MIN_HEIGHT_DP.dp)
                .background(SonnetTheme.colors.raised)
        }
        key(tries) {
            AsyncImage(
                model = req,
                contentDescription = block.alt.ifBlank {
                    stringResource(R.string.chapter_picture)
                },
                modifier = frame,
                contentScale = ContentScale.FillWidth,
                onSuccess = { ready = true },
                onError = { error = true }
            )
        }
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
            color = SonnetTheme.colors.textSoft
        )
        SonnetButton(
            stringResource(R.string.retry),
            onRetry,
            look = ButtonLook.Quiet,
            size = ButtonSize.Compact
        )
    }
}
