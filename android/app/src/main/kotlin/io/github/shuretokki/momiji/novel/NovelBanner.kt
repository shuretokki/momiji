package io.github.shuretokki.momiji.novel

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import io.github.shuretokki.momiji.appearance.CoverQuality
import io.github.shuretokki.momiji.design.FeaturedCoverSide
import io.github.shuretokki.momiji.design.LocalSharedCover
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.coverTravel
import io.github.shuretokki.momiji.design.dockFadeSpring
import io.github.shuretokki.momiji.design.featuredCover
import io.github.shuretokki.momiji.design.featuredCoverCrop
import io.github.shuretokki.momiji.design.overCover
import io.github.shuretokki.momiji.design.shapeHeight
import io.github.shuretokki.momiji.design.sharedCover
import io.github.shuretokki.momiji.design.titleBrush
import io.github.shuretokki.momiji.plugin.picture
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Place novel details and actions over a full-width cover.
 *
 * Use a title gradient if cover artwork is unavailable.
 * For a featured banner, show source artwork after travel and loading.
 *
 * @param state Cover, title, and reading state for this banner.
 * @param callbacks Actions for this novel and its author.
 * @param textHeight Combined height of text and actions in pixels,
 *     used to position a cover fade.
 * @param onTextHeightChange Action that receives that combined height
 *     in pixels after layout.
 * @param opening Visible cover progress from zero to one, or null
 *     when content appears at once.
 */
@Composable
internal fun NovelBanner(
    state: NovelState,
    callbacks: NovelCallbacks,
    textHeight: () -> Int,
    onTextHeightChange: (Int) -> Unit,
    opening: (() -> Float)?
) {
    val route = state.route
    val home = route.fromHomeCover
    val key = route.source.coverKey(route.path)
    Box(
        Modifier.fillMaxWidth()
            .featuredCover(key.takeIf { home }, FeaturedCoverSide.Novel)
            .heightIn(min = BANNER_HEIGHT)
    ) {
        BannerArtwork(
            state,
            opening,
            textHeight,
            Modifier.matchParentSize()
        )
        val copy = Modifier.align(Alignment.BottomStart)
            .onSizeChanged { onTextHeightChange(it.height) }
        Column(
            (if (home) copy else copy.overCover(fadeOnEnter = false))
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
    Box(modifier) {
        val art = Modifier.fillMaxSize()
        if (home) {
            FeaturedBannerCover(state, textHeight, art)
        } else {
            BannerCover(
                state,
                opening,
                textHeight,
                art.sharedCover(key, tile = false)
            )
        }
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
    val enter = opening != null &&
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
    AsyncImage(
        req,
        contentDescription = null,
        modifier.dissolveBelow(textHeight, coverTravel())
            .drawBehind { if (drawn) drawRect(paint) },
        onError = { missing = true },
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun FeaturedBannerCover(
    state: NovelState,
    textHeight: () -> Int,
    modifier: Modifier = Modifier
) {
    val nav = LocalNavAnimatedContentScope.current.transition
    val scope = LocalSharedCover.current
    val atRest = {
        nav.currentState == EnterExitState.Visible && !nav.isRunning &&
            scope?.isTransitionActive != true
    }
    val req = bannerRequest(state, state.cover)
    val travel = coverTravel(fadeOnEnter = false)
    Box(modifier.dissolveBelow(textHeight)) {
        val art = Modifier.matchParentSize()
        val blend = key(req) {
            revealSourceCover(req, atRest, travel, art)
        }
        HomeCoverSeed(
            state.route,
            art.zIndex(-1f).graphicsLayer {
                alpha = if (blend() < 1f) 1f else 0f
            }
        )
    }
}

@Composable
private fun revealSourceCover(
    req: ImageRequest,
    atRest: () -> Boolean,
    travel: () -> Float,
    modifier: Modifier = Modifier
): () -> Float {
    var ready by remember { mutableStateOf(false) }
    var reveal by remember { mutableStateOf(false) }
    if (!reveal && ready && atRest()) {
        SideEffect { reveal = true }
    }
    val fade = animateFloatAsState(
        if (reveal) 1f else 0f,
        dockFadeSpring,
        label = "Source cover"
    )
    val blend = { fade.value * travel() }
    AsyncImage(
        req,
        null,
        modifier.graphicsLayer { alpha = blend() },
        onSuccess = { ready = true },
        alignment = featuredCoverCrop,
        contentScale = ContentScale.Crop
    )
    return blend
}

@Composable
private fun HomeCoverSeed(
    route: NovelPage,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val req = remember(ctx, route) {
        val ref = route.cover.picture(route.source)
        val pic = ref?.original()
        val cache = SingletonImageLoader.get(ctx).memoryCache
        val key = pic?.cacheKey()?.takeIf {
            cache?.get(MemoryCache.Key(it)) != null
        }
        ImageRequest.Builder(ctx).data(pic)
            .placeholderMemoryCacheKey(key ?: ref?.cacheKey()).build()
    }
    var failed by remember(req) { mutableStateOf(false) }
    val paint = remember(route.name) { titleBrush(route.name) }
    AsyncImage(
        req,
        null,
        modifier.drawBehind { if (failed) drawRect(paint) },
        onError = { failed = true },
        alignment = featuredCoverCrop,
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
    val quality = state.coverQuality
    return remember(ctx, url, route, quality) {
        val pic = url.picture(route.source)?.original()
        val seed = route.cover.takeUnless { route.fromHomeCover }
            .picture(route.source)
        val req = ImageRequest.Builder(ctx).data(pic)
            .memoryCacheKey("banner:$quality")
            .placeholderMemoryCacheKey(seed?.cacheKey())
            .crossfade(false)
        if (quality != CoverQuality.Original) {
            val _ = req.transformations(CoverSharpening(quality))
        }
        req.build()
    }
}

private const val COVER_BEHIND_TEXT_ALPHA = 0.12f

private fun Modifier.dissolveBelow(
    textHeight: () -> Int,
    travel: () -> Float = { 1f }
) = graphicsLayer {
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithCache {
    val top = (size.height - textHeight()).coerceAtLeast(0f)
    val h = size.height.coerceAtLeast(1f)
    val start = (top - FADE_HEIGHT.toPx()).coerceAtLeast(0f) / h
    val solid = 1f - travel()
    val faint = maxOf(solid, COVER_BEHIND_TEXT_ALPHA)
    val mask = Brush.verticalGradient(
        0f to Color.Black,
        start to Color.Black,
        (top / h) to Color.Black.copy(alpha = faint),
        1f to Color.Black.copy(alpha = solid)
    )
    onDrawWithContent {
        drawContent()
        drawRect(mask, blendMode = BlendMode.DstIn)
    }
}
