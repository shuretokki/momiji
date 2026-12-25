package io.github.shuretokki.sonnet.novel

import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.transformations
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.coverTravel
import io.github.shuretokki.sonnet.design.overCover
import io.github.shuretokki.sonnet.design.sharedCover
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.picture
import io.github.shuretokki.sonnet.shared.Dimens

private const val COVER_BEHIND_TEXT_ALPHA = 0.12f
private const val STATUS_BAR_ALPHA = 0.6f
private val FADE_HEIGHT = 120.dp

@Composable
internal fun NovelBanner(
    state: NovelState,
    onRead: (ChapterLink) -> Unit,
    opening: Boolean = false
) = Box(Modifier.fillMaxWidth().heightIn(min = 500.dp)) {
    val page = SonnetTheme.colors.page
    val textHeight = remember { mutableIntStateOf(0) }
    BannerCover(
        state,
        opening,
        textHeight,
        Modifier.matchParentSize()
    )
    Box(
        Modifier.overCover().fillMaxWidth().height(FADE_HEIGHT)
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
            .overCover().fillMaxWidth()
            .padding(horizontal = Dimens.spaceMd),
        Arrangement.spacedBy(Dimens.spaceXs)
    ) {
        BannerText(state, opening)
        BannerButtons(state, onRead, opening)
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
    opening: Boolean,
    textHeight: IntState,
    modifier: Modifier = Modifier
) {
    val route = state.route
    val enter = opening && LocalNavAnimatedContentScope.current
        .transition.currentState == EnterExitState.PreEnter
    val url = if (enter) {
        route.cover ?: state.cover
    } else {
        state.cover
    }
    val ctx = LocalContext.current
    val req = remember(ctx, url, route.cover, route.source) {
        val pic = url.picture(route.source)
        val key = route.cover.picture(route.source)?.cacheKey()
        ImageRequest.Builder(ctx).data(pic)
            .memoryCacheKey(pic?.let { "banner:${it.cacheKey()}" })
            .placeholderMemoryCacheKey(key)
            .transformations(CoverSharpening)
            .crossfade(false).build()
    }
    val name = route.source.coverKey(route.path)
        .takeIf { route.cover != null }
    AsyncImage(
        req,
        contentDescription = null,
        modifier.sharedCover(name, tile = false)
            .dissolveBelow(textHeight),
        alignment = Alignment.TopCenter,
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun BannerText(state: NovelState, opening: Boolean) {
    val novel = state.novel
    Text(
        state.title,
        Modifier.reveal(opening, Reveal.Title).semantics { heading() },
        color = SonnetTheme.colors.text,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        style = SonnetTheme.text.title
    )
    val status = novel?.status.orEmpty()
    val source = if (status.isBlank()) {
        state.sourceName
    } else {
        stringResource(
            R.string.status_on_source,
            status,
            state.sourceName
        )
    }
    val rating = novel?.rating?.let {
        stringResource(R.string.rating, it)
    }
    val facts = listOfNotNull(novel?.author, source, rating)
        .filter(String::isNotBlank)
    if (facts.isNotEmpty()) {
        Column(
            Modifier.reveal(opening, Reveal.Actions),
            Arrangement.spacedBy(Dimens.spaceXs)
        ) {
            for (fact in facts) {
                Text(
                    fact,
                    color = SonnetTheme.colors.text,
                    style = SonnetTheme.text.note
                )
            }
        }
    }
}

@Composable
private fun BannerButtons(
    state: NovelState,
    onRead: (ChapterLink) -> Unit,
    opening: Boolean
) = Row(
    Modifier.reveal(opening, Reveal.Actions).fillMaxWidth()
        .padding(vertical = Dimens.spaceSm),
    Arrangement.spacedBy(Dimens.spaceSm)
) {
    val first = state.firstChapter
    if (first != null) {
        Button({ onRead(first) }, Modifier.weight(1f)) {
            Icon(
                painterResource(R.drawable.ph_play_fill),
                null,
                Modifier.size(18.dp)
            )
            Text(
                stringResource(R.string.read),
                Modifier.padding(start = Dimens.spaceSm)
            )
        }
    }
    val website = state.website
    if (website != null) {
        val browser = LocalUriHandler.current
        OutlinedButton(
            { browser.openUri(website) },
            Modifier.weight(1f)
        ) {
            Icon(
                painterResource(R.drawable.ph_globe),
                null,
                Modifier.size(18.dp)
            )
            Text(
                stringResource(R.string.website),
                Modifier.padding(start = Dimens.spaceSm)
            )
        }
    }
}
