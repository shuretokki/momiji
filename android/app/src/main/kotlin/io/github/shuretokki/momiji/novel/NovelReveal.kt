package io.github.shuretokki.momiji.novel

import android.os.Build
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.shuretokki.momiji.design.COVER_TEXT_START
import io.github.shuretokki.momiji.design.LocalSharedCover
import io.github.shuretokki.momiji.design.coverOpacity
import io.github.shuretokki.momiji.design.pageMoveSpring

/**
 * Follow cover motion on a title's first entrance.
 *
 * @param featured Whether artwork already drives this entrance.
 * @return A function that reads travel progress, or null when
 *     content appears at once.
 */
@Composable
internal fun rememberNovelReveal(featured: Boolean): (() -> Float)? {
    if (!novelOpening() || featured) return null
    val nav = LocalNavAnimatedContentScope.current.transition
    val travel = nav.animateFloat({ pageMoveSpring }, "Title reveal") {
        if (it == EnterExitState.PreEnter) 0f else 1f
    }
    return { travel.value }
}

/**
 * Decide whether to animate details on first entry from a shared cover.
 *
 * @return True for an initial navigation entrance with a shared cover.
 */
@Composable
internal fun novelOpening(): Boolean {
    if (LocalSharedCover.current == null) return false
    val nav = LocalNavAnimatedContentScope.current.transition
    var seen by rememberSaveable { mutableStateOf(false) }
    val enter = remember {
        !seen && nav.currentState == EnterExitState.PreEnter
    }
    SideEffect { seen = true }
    return enter
}

private val REVEAL_RADIUS = 12.dp

/**
 * Fade in and sharpen a part of a novel page on entry.
 *
 * @param opening Entrance progress from zero to one, or null to
 *     leave appearance as-is.
 * @param part Page part that sets a delay before its reveal.
 * @return Modifier for this part, or original modifier without a clock.
 */
internal fun Modifier.reveal(
    opening: (() -> Float)?,
    part: Reveal
): Modifier {
    if (opening == null) return this
    return graphicsLayer {
        alpha = part.opacity(opening())
        val r = if (alpha > 0f) {
            REVEAL_RADIUS.toPx() * (1f - alpha)
        } else {
            0f
        }
        renderEffect = transitionBlur(r)
    }
}

/**
 * Prepare blur for a novel entrance on supported Android versions.
 *
 * @param radiusPx Blur radius in pixels on both axes.
 * @param edgeTreatment How to sample past an element's edge.
 * @return Blur effect, or null for nonpositive radii and unsupported
 *     Android versions.
 */
internal fun transitionBlur(
    radiusPx: Float,
    edgeTreatment: TileMode = TileMode.Decal
): RenderEffect? = if (supportsBlurEffect && radiusPx > 0f) {
    BlurEffect(radiusPx, radiusPx, edgeTreatment)
} else {
    null
}

internal val supportsBlurEffect
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private const val FACTS_START = 0.25f
private const val ACTIONS_START = 0.6f
private const val DETAILS_START = 0.7f

internal enum class Reveal(private val start: Float) {
    Backdrop(0f),
    Facts(FACTS_START),
    Title(COVER_TEXT_START),
    Actions(ACTIONS_START),
    Details(DETAILS_START);

    /**
     * Fade this part over its remaining travel.
     *
     * @param progress Cover progress from zero to one.
     * @return Opacity clamped to zero through one.
     */
    fun opacity(progress: Float) = coverOpacity(progress, start)
}
