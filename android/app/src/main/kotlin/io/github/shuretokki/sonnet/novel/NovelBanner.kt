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
import androidx.compose.runtime.IntState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.State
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

private val BANNER_HEIGHT = 500.dp
private const val COVER_BEHIND_TEXT_ALPHA = 0.12f
private const val STATUS_BAR_ALPHA = 0.6f
private val FADE_HEIGHT = 120.dp

@Composable
internal fun NovelBanner(
    state: NovelState,
    callbacks: NovelCallbacks,
    textHeight: MutableIntState,
    opening: State<Float>?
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
            .onSizeChanged { textHeight.intValue = it.height }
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

@Composable
private fun Modifier.dissolveBelow(textHeight: IntState): Modifier {
    val travel = coverTravel()
    return graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }.drawWithContent {
        drawContent()
        val top = size.height - textHeight.intValue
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

@Composable
private fun BannerCover(
    state: NovelState,
    opening: State<Float>?,
    textHeight: IntState,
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
