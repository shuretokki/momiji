package io.github.shuretokki.sonnet.novel

import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.coverTravel
import io.github.shuretokki.sonnet.design.overCover
import io.github.shuretokki.sonnet.design.shapeHeight
import io.github.shuretokki.sonnet.design.sharedCover
import io.github.shuretokki.sonnet.design.titleBrush
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

/**
 * Place novel details and actions over a full-width cover.
 *
 * Use a background based on a novel's title if its cover is absent
 * or fails to load.
 *
 * @param state Cover, title, and reading state for this banner.
 * @param callbacks Actions for this novel and its author.
 * @param textHeight Combined height of text and actions in pixels,
 *     used to position a cover fade.
 * @param onTextHeightChange Action that receives that combined height
 *     in pixels after layout.
 * @param opening Elapsed entrance time in milliseconds, or null for
 *     immediate display.
 */
@Composable
internal fun NovelBanner(
    state: NovelState,
    callbacks: NovelCallbacks,
    textHeight: () -> Int,
    onTextHeightChange: (Int) -> Unit,
    opening: (() -> Float)?
) = Box(Modifier.fillMaxWidth().heightIn(min = BANNER_HEIGHT)) {
    val page = SonnetTheme.colors.page
    BannerCover(
        state,
        opening,
        textHeight,
        Modifier.matchParentSize()
    )
    Box(
        Modifier.overCover().fillMaxWidth().shapeHeight(FADE_HEIGHT)
            .background(
                Brush.verticalGradient(
                    listOf(
                        page.copy(alpha = STATUS_BAR_ALPHA),
                        page.copy(alpha = 0f)
                    )
                )
            )
    )
    Column(
        Modifier.align(Alignment.BottomStart)
            .onSizeChanged { onTextHeightChange(it.height) }
            .overCover(fadeOnEnter = false).fillMaxWidth()
            .padding(horizontal = Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceXs)
    ) {
        BannerText(state, opening, callbacks.onAuthor)
        BannerButtons(
            state,
            callbacks,
            Modifier.reveal(opening, Reveal.Actions)
        )
    }
}

private val BANNER_HEIGHT = 500.dp
private const val STATUS_BAR_ALPHA = 0.6f
private val FADE_HEIGHT = 120.dp

@Composable
private fun BannerCover(
    state: NovelState,
    opening: (() -> Float)?,
    textHeight: () -> Int,
    modifier: Modifier = Modifier
) {
    val route = state.route
    val enter = opening != null && LocalNavAnimatedContentScope.current
        .transition.currentState == EnterExitState.PreEnter
    val url = if (enter) {
        route.cover ?: state.cover
    } else {
        state.cover
    }
    val ctx = LocalContext.current
    val req = remember(ctx, url, route.cover, route.source) {
        val pic = url.picture(route.source)?.original()
        val key = route.cover.picture(route.source)?.cacheKey()
        ImageRequest.Builder(ctx).data(pic)
            .memoryCacheKey(pic?.let { "banner:${it.cacheKey()}" })
            .placeholderMemoryCacheKey(key)
            .transformations(CoverSharpening)
            .crossfade(false).build()
    }
    var missing by remember(req) { mutableStateOf(false) }
    val drawn = url == null || missing
    val paint = remember(route.name) { titleBrush(route.name) }
    AsyncImage(
        req,
        contentDescription = null,
        modifier
            .sharedCover(
                route.source.coverKey(route.path),
                tile = false
            )
            .dissolveBelow(textHeight)
            .drawBehind { if (drawn) drawRect(paint) },
        onError = { missing = true },
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop
    )
}

private const val COVER_BEHIND_TEXT_ALPHA = 0.12f

@Composable
private fun Modifier.dissolveBelow(textHeight: () -> Int): Modifier {
    val travel = coverTravel()
    return graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }.drawWithContent {
        drawContent()
        val top = size.height - textHeight()
        val solid = 1f - travel()
        val faint = maxOf(solid, COVER_BEHIND_TEXT_ALPHA)
        drawRect(
            Brush.verticalGradient(
                0f to Color.Black,
                (top - FADE_HEIGHT.toPx()) / size.height to Color.Black,
                top / size.height to Color.Black.copy(alpha = faint),
                1f to Color.Black.copy(alpha = solid)
            ),
            blendMode = BlendMode.DstIn
        )
    }
}
