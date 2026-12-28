package io.github.shuretokki.momiji.source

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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import coil3.decode.DataSource
import coil3.request.ImageRequest
import io.github.shuretokki.momiji.design.COVER_RATIO
import io.github.shuretokki.momiji.design.LocalSharedCover
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.Timing
import io.github.shuretokki.momiji.design.glassRim
import io.github.shuretokki.momiji.design.loadingCoverBrush
import io.github.shuretokki.momiji.design.pressFeedback
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.design.quickLook
import io.github.shuretokki.momiji.design.sharedCover
import io.github.shuretokki.momiji.design.timedFade
import io.github.shuretokki.momiji.design.titleBrush
import io.github.shuretokki.momiji.design.titleCover
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show a novel's title while its cover picture loads.
 *
 * With a missing or failed picture, draw a cover from its title.
 *
 * Name this novel outside this cover for screen readers.
 *
 * @param picture Source picture with a loading color if known. Pass
 *     null when a title has no picture.
 * @param title Novel name.
 * @param modifier Layout that sets a cover width.
 * @param shareKey Name from [SourceKey.coverKey] when this cover grows
 *     into a novel page, or null for a standalone cover.
 * @param face What shows besides a picture.
 */
@Composable
internal fun Cover(
    picture: SourcePicture?,
    title: String,
    modifier: Modifier = Modifier,
    shareKey: String? = null,
    face: CoverFace = CoverFace.Plain
) = Box(
    modifier.aspectRatio(COVER_RATIO)
        .sharedCover(shareKey, tile = true)
        .clearAndSetSemantics { },
    Alignment.Center
) {
    val src = picture?.copy(loadingColor = null)
    var missing by remember(src) { mutableStateOf(src == null) }
    if (missing) {
        Box(Modifier.fillMaxSize().missingFace(title, face))
        return@Box
    }
    LoadingFace(title, face, picture?.loadingColor)
    CoverImage(
        tileRequest(src),
        shareKey,
        glass = face == CoverFace.Glass
    ) {
        missing = true
    }
}

@Composable
private fun LoadingFace(title: String, face: CoverFace, argb: Int?) {
    val c = MomijiTheme.colors
    val fill = remember(argb, c.raised) {
        argb?.let(::loadingCoverBrush) ?: SolidColor(c.raised)
    }
    val ink = if (argb == null) c.textSoft else c.onHero
    Box(Modifier.fillMaxSize().background(fill), Alignment.Center) {
        Text(
            if (face == CoverFace.Wordless) "" else title,
            Modifier.padding(Dimens.spaceSm),
            color = ink,
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.label
        )
    }
}

@Composable
private fun Modifier.missingFace(title: String, face: CoverFace) =
    when (face) {
        CoverFace.Plain -> titleCover(title)

        CoverFace.Glass -> rim(on = true).titleCover(title)

        CoverFace.Wordless ->
            background(remember(title) { titleBrush(title) })
    }

@Composable
private fun Modifier.rim(on: Boolean) =
    if (on) glassRim(MomijiTheme.shapes.medium) else this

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
 * @param novel Title and cover to show.
 * @param source Plugin that serves this title.
 * @param onClick Action when a person taps this tile.
 * @param cover Cover transition options.
 * @param onQuickLook Action on a long press, or null to skip previews.
 */
@Composable
internal fun NovelTile(
    novel: NovelLink,
    source: SourceKey,
    onClick: () -> Unit,
    cover: ListCoverOptions = ListCoverOptions(),
    onQuickLook: (() -> Unit)? = null
) = Column(
    Modifier.pressQuiet(
        hold = onQuickLook?.let { quickLook(it) },
        onClick = onClick
    ).pressFeedback(),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    val labels = titleLabels(
        novel.kind ?: novel.defaultKind ?: TitleKind.Novel,
        TitleLabelPlace.TileWithoutNote
    )
    LabeledCover(labels) {
        Cover(
            novel.cover.picture(source),
            novel.name,
            Modifier.fillMaxWidth(),
            cover.shareKey,
            CoverFace.Glass
        )
    }
    LabeledName(
        novel.name,
        labels,
        MomijiTheme.text.tile,
        maxLines = 2
    )
}
