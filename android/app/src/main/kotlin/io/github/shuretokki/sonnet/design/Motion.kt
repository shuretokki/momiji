package io.github.shuretokki.sonnet.design

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass.Initial
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val PAGE_DURATION_MS = 350
private const val DOCK_DURATION_MS = 220
private const val PRESS_DURATION_MS = 200
private const val PRESS_DELAY_MS = 60L
private const val TAP_PRESS_MS = 60L
private const val PRESSED_SCALE = 0.97f
private const val PRESS_SCALE_THRESHOLD = 0.001f
private val RISE = 12.dp
private const val UNDERLAY_SHIFT_FRACTION = 0.3f
private const val UNDERLAY_ALPHA = 0.9f

internal val pageSlideSpring = spring<IntOffset>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = stiffness(PAGE_DURATION_MS)
)
internal val pageFadeSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = stiffness(PAGE_DURATION_MS)
)
internal val dockSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = stiffness(DOCK_DURATION_MS)
)
internal val menuSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = stiffness(PRESS_DURATION_MS)
)
private val pressSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = stiffness(PRESS_DURATION_MS),
    visibilityThreshold = PRESS_SCALE_THRESHOLD
)

internal fun stiffness(durationMs: Int): Float {
    val duration = durationMs.milliseconds
    // see https://developer.apple.com/videos/play/wwdc2023/10158/
    val omega = 2 * PI / duration.toDouble(DurationUnit.SECONDS)
    return (omega * omega).toFloat()
}

internal fun pageSlide(endSign: Int, isPop: Boolean): ContentTransform {
    val below: (Int) -> Int = {
        (-endSign * it * UNDERLAY_SHIFT_FRACTION).roundToInt()
    }
    val edge: (Int) -> Int = { endSign * it }
    return if (isPop) {
        val enter = slideInHorizontally(pageSlideSpring, below) +
            fadeIn(pageFadeSpring, initialAlpha = UNDERLAY_ALPHA)
        enter togetherWith slideOutHorizontally(pageSlideSpring, edge)
    } else {
        val exit = slideOutHorizontally(pageSlideSpring, below) +
            fadeOut(pageFadeSpring, targetAlpha = UNDERLAY_ALPHA)
        slideInHorizontally(pageSlideSpring, edge) togetherWith exit
    }
}

/**
 * Fade content in while it rises a little.
 *
 * @param key Play again when this changes. Rotation does not replay.
 */
@Composable
internal fun Modifier.riseIn(key: String): Modifier {
    var played by rememberSaveable(key) { mutableStateOf(false) }
    val seen = remember(key) { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(seen) {
        val _ = seen.animateTo(1f, pageFadeSpring)
        played = true
    }
    return graphicsLayer {
        alpha = seen.value
        translationY = RISE.toPx() * (1f - seen.value)
    }
}

/**
 * Shrink a little while pressed.
 *
 * Put this before a clip and a click, because a highlight must shrink
 * with its button.
 */
@Composable
internal fun Modifier.pressFeedback(): Modifier {
    val zoom = remember { Animatable(1f) }
    return pointerInput(zoom) {
        val scale = coroutineContext[MotionDurationScale]
        if (scale?.scaleFactor == 0f) return@pointerInput
        coroutineScope {
            var release: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(false, Initial)
                release?.cancel()
                val press = launch { zoom.pressWhenHeld() }
                val up = waitForUpOrCancellation(Initial)
                press.cancel()
                val tap = up != null &&
                    up.uptimeMillis - down.uptimeMillis < PRESS_DELAY_MS
                release = launch {
                    if (tap) zoom.pressBriefly()
                    val _ = zoom.animateTo(1f, pressSpring)
                }
            }
        }
    }.graphicsLayer {
        scaleX = zoom.value
        scaleY = zoom.value
    }
}

private suspend fun Animatable<Float, *>.pressWhenHeld() {
    delay(PRESS_DELAY_MS)
    val _ = animateTo(PRESSED_SCALE, pressSpring)
}

private suspend fun Animatable<Float, *>.pressBriefly() {
    val _ = withTimeoutOrNull(TAP_PRESS_MS) {
        animateTo(PRESSED_SCALE, pressSpring)
    }
}
