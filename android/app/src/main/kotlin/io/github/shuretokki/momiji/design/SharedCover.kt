package io.github.shuretokki.momiji.design

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope.PlaceholderSize
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/**
 * Match covers by path across pages and animate between their shapes.
 *
 * @param path Shared key for this cover, or null to use clipping only.
 * @param tile Whether this cover has rounded corners at rest.
 * @return Modifier for shared cover travel, or plain clipping when
 *     there is no key or shared transition scope.
 */
@Composable
internal fun Modifier.sharedCover(
    path: String?,
    tile: Boolean
): Modifier {
    val rest = if (tile) MomijiTheme.shapes.medium else RectangleShape
    val scope = LocalSharedCover.current
    if (scope == null || path == null) return clip(rest)
    return sharedPicture(scope, path, tile, rest)
}

@Composable
private fun Modifier.sharedPicture(
    scope: CoverStage,
    path: String,
    tile: Boolean,
    rest: Shape
): Modifier {
    val nav = LocalNavAnimatedContentScope.current
    val frac = nav.transition.animateFloat(
        transitionSpec = { pageMoveSpring },
        label = "Cover corners"
    ) { if ((it == EnterExitState.Visible) == tile) 1f else 0f }
    val morph = rememberCoverShape(MomijiTheme.shapes.medium) {
        frac.value
    }
    val cover = scope.rememberSharedContentState(path, scope.config)
    return with(scope) {
        sharedElement(cover, nav, boundsTransform = coverBounds)
    }.graphicsLayer {
        clip = true
        shape = if (cover.isMatchFound) morph.value else rest
    }
}

internal val LocalSharedCover =
    compositionLocalOf<CoverStage?> { null }

private const val FEATURED_CROP_BIAS = -0.25f
internal val featuredCoverCrop = BiasAlignment(0f, FEATURED_CROP_BIAS)

/**
 * Blend a novel banner over its featured Home cover as both resize.
 *
 * Draw each banner in its page layer to keep pinned controls visible.
 *
 * @param coverKey Key shared by both banners, or null to skip matching.
 * @param side Page whose placeholder sets banner space during travel.
 * @return Modifier with shared bounds, plain clipping without a scope,
 *     or its receiver without a key.
 */
@Composable
internal fun Modifier.featuredCover(
    coverKey: String?,
    side: FeaturedCoverSide
): Modifier {
    val scope = LocalSharedCover.current
    if (coverKey == null || scope == null) {
        return if (coverKey == null) this else clip(RectangleShape)
    }
    val nav = LocalNavAnimatedContentScope.current
    return with(scope) {
        sharedBounds(
            rememberSharedContentState(FeaturedArtworkKey(coverKey)),
            nav,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
            boundsTransform = coverBounds,
            resizeMode = ResizeMode.RemeasureToBounds,
            placeholderSize = side.placeholder,
            renderInOverlayDuringTransition = false
        )
    }.clip(RectangleShape)
}

internal enum class FeaturedCoverSide(
    val placeholder: PlaceholderSize
) {
    Home(PlaceholderSize.AnimatedSize),
    Novel(PlaceholderSize.ContentSize)
}

private data class FeaturedArtworkKey(val key: String)

internal const val COVER_TEXT_START = 0.45f

/**
 * Fade content over its remaining cover travel.
 *
 * @param progress Visible fraction of this page.
 * @param start Fraction below one where content starts to appear.
 * @return Opacity clamped to zero through one.
 */
internal fun coverOpacity(progress: Float, start: Float) =
    ((progress - start) / (1f - start)).coerceIn(0f, 1f)

/**
 * Track how visible page content is while a cover travels.
 *
 * @param fadeOnEnter False if title details handle their own entrance.
 * @return Reader of opacity, from 0 to 1. Always 1 at rest.
 */
@Composable
internal fun coverTravel(fadeOnEnter: Boolean = true): () -> Float {
    val scope = LocalSharedCover.current ?: return { 1f }
    val fade = LocalNavAnimatedContentScope.current.transition
        .animateFloat(
            transitionSpec = { pageMoveSpring },
            label = "Content over cover"
        ) {
            when (it) {
                EnterExitState.PreEnter -> if (fadeOnEnter) 0f else 1f
                EnterExitState.Visible -> 1f
                EnterExitState.PostExit -> 0f
            }
        }
    return {
        if (scope.isTransitionActive) {
            coverOpacity(fade.value, COVER_TEXT_START)
        } else {
            1f
        }
    }
}

/**
 * Draw content above a traveling cover.
 *
 * @param fadeOnEnter Whether to apply shared cover opacity on entry.
 * @return Modifier that overlays a cover and preserves fading during
 *     exit, or its receiver outside a shared transition scope.
 */
@Composable
internal fun Modifier.overCover(fadeOnEnter: Boolean = true): Modifier {
    val scope = LocalSharedCover.current ?: return this
    val layer = with(scope) {
        renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
    }
    val travel = coverTravel(fadeOnEnter)
    return layer.graphicsLayer { alpha = travel() }
}

@Composable
private fun rememberCoverShape(
    round: CornerBasedShape,
    fraction: () -> Float
): State<CornerBasedShape> = remember(round, fraction) {
    derivedStateOf {
        // a spring can pass zero. Negative corners crash an outline.
        val scale = fraction().coerceIn(0f, 1f)
        round.copy(object : CornerSize {
            override fun toPx(
                shapeSize: Size,
                density: Density
            ): Float = round.topStart.toPx(shapeSize, density) * scale
        })
    }
}

private val coverBounds = BoundsTransform { _, _ ->
    momijiMotion.slowSpatialSpec<Rect>()
}
