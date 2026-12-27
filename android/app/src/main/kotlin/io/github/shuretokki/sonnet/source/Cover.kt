package io.github.shuretokki.sonnet.source

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import coil3.decode.DataSource
import coil3.request.ImageRequest
import io.github.shuretokki.sonnet.design.COVER_RATIO
import io.github.shuretokki.sonnet.design.LocalSharedCover
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.Timing
import io.github.shuretokki.sonnet.design.glassRim
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.design.pressQuiet
import io.github.shuretokki.sonnet.design.quickLook
import io.github.shuretokki.sonnet.design.sharedCover
import io.github.shuretokki.sonnet.design.timedFade
import io.github.shuretokki.sonnet.design.titleCover
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Show a novel's title while its cover picture loads.
 *
 * With a missing or failed picture, draw a cover from its title.
 *
 * Name this novel outside this cover for screen readers.
 *
 * @param picture Source picture, or null when a source has none.
 * @param title Novel name.
 * @param modifier Layout that sets a cover width.
 * @param shareKey Name from [SourceKey.coverKey] when this cover grows
 *     into a novel page, or null for a standalone cover.
 * @param glass Whether its edge bends and catches light in a style
 *     with edges. Covers inside a card or a row stay flat.
 */
@Composable
internal fun Cover(
    picture: SourcePicture?,
    title: String,
    modifier: Modifier = Modifier,
    shareKey: String? = null,
    glass: Boolean = false
) = Box(
    modifier.aspectRatio(COVER_RATIO)
        .sharedCover(shareKey, tile = true)
        .background(SonnetTheme.colors.raised)
        .clearAndSetSemantics { },
    Alignment.Center
) {
    var missing by remember(picture) { mutableStateOf(picture == null) }
    if (missing) {
        Box(Modifier.fillMaxSize().rim(glass).titleCover(title))
        return@Box
    }
    Text(
        title,
        Modifier.padding(Dimens.spaceSm),
        color = SonnetTheme.colors.textSoft,
        textAlign = TextAlign.Center,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.label
    )
    CoverImage(tileRequest(picture), shareKey, glass) {
        missing = true
    }
}

@Composable
private fun Modifier.rim(on: Boolean) =
    if (on) glassRim(SonnetTheme.shapes.medium) else this

@Composable
private fun tileRequest(picture: SourcePicture?): ImageRequest {
    val ctx = LocalContext.current
    return remember(ctx, picture) {
        ImageRequest.Builder(ctx).data(picture).build()
    }
}

@Composable
private fun CoverImage(
    req: ImageRequest,
    shareKey: String?,
    glass: Boolean,
    onMissing: () -> Unit
) {
    val shared = LocalSharedCover.current.takeIf { shareKey != null }
    val moves = shared?.isTransitionActive == true
    val ctx = rememberCoroutineScope().coroutineContext
    val motion = ctx[MotionDurationScale]
    val source = remember(req) { mutableStateOf<DataSource?>(null) }
    val fade = remember(req) { Animatable(0f) }
    val net = source.value == DataSource.NETWORK
    LaunchedEffect(fade, net, moves) {
        if (moves || motion?.scaleFactor == 0f) {
            fade.snapTo(1f)
        } else if (net) {
            val _ = fade.animateTo(
                1f,
                timedFade(
                    Timing.COVER_FADE_MS,
                    easing = LinearOutSlowInEasing
                )
            )
        }
    }
    AsyncImage(
        req,
        contentDescription = null,
        Modifier.fillMaxSize()
            .graphicsLayer {
                val blend = source.value == DataSource.NETWORK &&
                    motion?.scaleFactor != 0f &&
                    shared?.isTransitionActive != true
                alpha = if (blend) fade.value else 1f
            }
            .rim(glass && source.value != null),
        onLoading = { source.value = null },
        onError = { onMissing() },
        onSuccess = { source.value = it.result.dataSource },
        contentScale = ContentScale.Crop
    )
}

/**
 * Open a novel from a tile with its cover and title.
 *
 * @param picture Cover picture, or null to draw one from its title.
 * @param title Novel name below this cover.
 * @param onClick Action when a person taps this tile.
 * @param shareKey Cover transition key, or null for a standalone tile.
 * @param onQuickLook Action on a long press, or null to skip previews.
 */
@Composable
internal fun NovelTile(
    picture: SourcePicture?,
    title: String,
    onClick: () -> Unit,
    shareKey: String? = null,
    onQuickLook: (() -> Unit)? = null
) = Column(
    Modifier.pressQuiet(
        hold = onQuickLook?.let { quickLook(it) },
        onClick = onClick
    ).pressFeedback(),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    Cover(picture, title, Modifier.fillMaxWidth(), shareKey, true)
    Text(
        title,
        color = SonnetTheme.colors.text,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.tile
    )
}
