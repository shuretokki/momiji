package io.github.shuretokki.momiji.novel

import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.coverTravel
import io.github.shuretokki.momiji.design.featuredCoverCrop
import io.github.shuretokki.momiji.design.overCover
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.design.sharedCover
import io.github.shuretokki.momiji.design.titleBrush
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Place novel details and actions over a full-width cover.
 *
 * Use a background based on a novel's title if its cover is absent
 * or fails to load. Prefer route artwork during entrance. Use source
 * artwork after entrance and when returning.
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
    val moves = state.route.fromHomeCover
    BannerArtwork(
        state,
        opening,
        textHeight,
        Modifier.matchParentSize()
    )
    Column(
        Modifier.align(Alignment.BottomStart)
            .onSizeChanged { onTextHeightChange(it.height) }
            .overCover(fadeOnEnter = moves, featured = moves)
            .fillMaxWidth()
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
private fun BannerArtwork(
    state: NovelState,
    opening: (() -> Float)?,
    textHeight: () -> Int,
    modifier: Modifier = Modifier
) {
    val route = state.route
    val key = route.source.coverKey(route.path)
    val home = route.fromHomeCover
    val stage = if (home) {
        modifier.sharedCover(key, tile = false, featured = true)
    } else {
        modifier
    }
    Box(stage) {
        val art = Modifier.fillMaxSize()
        BannerCover(
            state,
            opening,
            textHeight,
            if (home) art else art.sharedCover(key, tile = false)
        )
        BannerShade(if (home) Modifier else Modifier.overCover())
    }
}

@Composable
private fun BannerShade(modifier: Modifier = Modifier) {
    val page = MomijiTheme.colors.page
    val shade = Brush.verticalGradient(
        listOf(
            page.copy(alpha = STATUS_BAR_ALPHA),
            page.copy(alpha = 0f)
        )
    )
    Box(
        modifier.fillMaxWidth().shapeHeight(FADE_HEIGHT)
            .background(shade)
    )
}

@Composable
private fun BannerCover(
    state: NovelState,
    opening: (() -> Float)?,
    textHeight: () -> Int,
    modifier: Modifier = Modifier
) {
    val route = state.route
    val enter = (route.fromHomeCover || opening != null) &&
        LocalNavAnimatedContentScope.current.transition.currentState ==
        EnterExitState.PreEnter
    val url = if (enter) {
        route.cover ?: state.cover
    } else {
        state.cover
    }
    val req = bannerRequest(state, url)
    var missing by remember(req) { mutableStateOf(false) }
    val drawn = url == null || missing
    val paint = remember(route.name) { titleBrush(route.name) }
    val crop = if (route.fromHomeCover) {
        featuredCoverCrop
    } else {
        Alignment.TopCenter
    }
    AsyncImage(
        req,
        contentDescription = null,
        modifier.dissolveBelow(textHeight, route.fromHomeCover)
            .drawBehind { if (drawn) drawRect(paint) },
        onError = { missing = true },
        alignment = crop,
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun bannerRequest(
    state: NovelState,
    url: String?
): ImageRequest {
    val route = state.route
    val ctx = LocalContext.current
    return remember(ctx, url, route) {
        val pic = url.picture(route.source)?.original()
        val seed = route.cover.picture(route.source)
        val ref = if (route.fromHomeCover) seed?.original() else seed
        ImageRequest.Builder(ctx).data(pic)
            .memoryCacheKey(pic?.let { "banner:${it.cacheKey()}" })
            .placeholderMemoryCacheKey(ref?.cacheKey())
            .transformations(CoverSharpening)
            .crossfade(false).build()
    }
}

private const val COVER_BEHIND_TEXT_ALPHA = 0.12f

@Composable
private fun Modifier.dissolveBelow(
    textHeight: () -> Int,
    featured: Boolean
): Modifier {
    val travel = if (featured) null else coverTravel()
    return graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }.drawWithContent {
        drawContent()
        val top = size.height - textHeight()
        val solid = 1f - (travel?.invoke() ?: 1f)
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
