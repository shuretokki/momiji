package io.github.shuretokki.momiji.design

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope.PlaceholderSize
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
        transitionSpec = { dockSpring },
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
 * @param coverKey Key shared by both banners, or null to skip matching.
 * @param side Artwork and fade behavior for its side of travel.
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
            enter = side.enter,
            exit = side.exit,
            boundsTransform = coverBounds,
            resizeMode = ResizeMode.RemeasureToBounds,
            placeholderSize = side.placeholder,
            zIndexInOverlay = side.z
        )
    }.clip(RectangleShape)
}

private const val FEATURED_BANNER_OVERLAY_Z_INDEX = 0.5f

internal enum class FeaturedCoverSide(
    val enter: EnterTransition,
    val exit: ExitTransition,
    val placeholder: PlaceholderSize,
    val z: Float
) {
    Home(
        fadeIn(dockFadeSpring),
        fadeOut(dockFadeSpring),
        PlaceholderSize.AnimatedSize,
        0f
    ),
    Novel(
        fadeIn(dockFadeSpring),
        fadeOut(dockFadeSpring),
        PlaceholderSize.ContentSize,
        FEATURED_BANNER_OVERLAY_Z_INDEX
    )
}

private data class FeaturedArtworkKey(val key: String)

private const val TEXT_FADE_MS = 100
private const val TRAVEL_MS = 160

/**
 * Track how visible page content is while a cover travels.
 *
 * @return Reader of opacity, from 0 to 1. Always 1 at rest.
 */
@Composable
internal fun coverTravel(): () -> Float {
    val scope = LocalSharedCover.current ?: return { 1f }
    val fade = LocalNavAnimatedContentScope.current.transition
        .animateFloat(
            transitionSpec = {
                val enter = targetState == EnterExitState.Visible
                tween(TEXT_FADE_MS, if (enter) TRAVEL_MS else 0)
            },
            label = "Content over cover"
        ) { if (it == EnterExitState.Visible) 1f else 0f }
    return { if (scope.isTransitionActive) fade.value else 1f }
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
    val nav = LocalNavAnimatedContentScope.current
    val layer = with(scope) {
        renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
    }
    val exits = nav.transition.targetState == EnterExitState.PostExit
    val travel = coverTravel()
    return layer.graphicsLayer {
        if (fadeOnEnter || exits) alpha = travel()
    }
}

@Composable
private fun rememberCoverShape(
    round: CornerBasedShape,
    fraction: () -> Float
): State<CornerBasedShape> = remember(round, fraction) {
    derivedStateOf {
        // a spring can pass zero. Negative corners crash an outline.
        val scale = fraction().coerceAtLeast(0f)
        round.copy(object : CornerSize {
            override fun toPx(
                shapeSize: Size,
                density: Density
            ): Float = round.topStart.toPx(shapeSize, density) * scale
        })
    }
}

private val coverBounds = BoundsTransform { _, _ ->
    momijiMotion.defaultSpatialSpec<Rect>()
}
