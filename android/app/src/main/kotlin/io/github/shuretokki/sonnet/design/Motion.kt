package io.github.shuretokki.sonnet.design

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass.Initial
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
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

/**
 * Slide a page over an underlying page that shifts and fades.
 *
 * @param endSign Direction of layout end, +1 for right or -1 for left.
 * @param isPop Whether navigation returns to an underlying page.
 * @return Paired enter and exit transitions for this page change.
 */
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

private const val SLOW_SPRING_MS = 350
private const val DEFAULT_SPRING_MS = 220
private const val FAST_SPRING_MS = 200
private const val PRESS_DELAY_MS = 60L
private const val TAP_PRESS_MS = 60L
private const val PRESSED_SCALE = 0.97f
private const val PRESS_SCALE_THRESHOLD = 0.001f
private const val UNDERLAY_SHIFT_FRACTION = 0.3f
private const val UNDERLAY_ALPHA = 0.9f

private object AppleMotionScheme : MotionScheme {
    override fun <T> slowSpatialSpec() = appleSpring<T>(SLOW_SPRING_MS)

    override fun <T> defaultSpatialSpec() =
        appleSpring<T>(DEFAULT_SPRING_MS)

    override fun <T> fastSpatialSpec() = appleSpring<T>(FAST_SPRING_MS)

    override fun <T> slowEffectsSpec() = slowSpatialSpec<T>()

    override fun <T> defaultEffectsSpec() = defaultSpatialSpec<T>()

    override fun <T> fastEffectsSpec() = fastSpatialSpec<T>()
}

internal val sonnetMotion: MotionScheme = AppleMotionScheme
internal val pageSlideSpring = sonnetMotion.slowSpatialSpec<IntOffset>()
internal val pageMoveSpring = sonnetMotion.slowSpatialSpec<Float>()
internal val pageFadeSpring = sonnetMotion.slowEffectsSpec<Float>()
internal val dockSpring = sonnetMotion.defaultSpatialSpec<Float>()
internal val dockFadeSpring = sonnetMotion.defaultEffectsSpec<Float>()
internal val menuSpring = sonnetMotion.fastSpatialSpec<Float>()
internal val menuFadeSpring = sonnetMotion.fastEffectsSpec<Float>()

private val pressSpring = appleSpring(
    FAST_SPRING_MS,
    threshold = PRESS_SCALE_THRESHOLD
)

private fun <T> appleSpring(
    durationMs: Int,
    bounce: Float = 0f,
    threshold: T? = null
) = spring(
    dampingRatio = 1f - bounce,
    stiffness = stiffness(durationMs),
    visibilityThreshold = threshold
)

private fun stiffness(durationMs: Int): Float {
    // see https://developer.apple.com/videos/play/wwdc2023/10158/
    val t = durationMs.milliseconds.toDouble(DurationUnit.SECONDS) // s
    val omega = 2 * PI / t // rad/s
    return (omega * omega).toFloat()
}

/**
 * Shrink a control briefly on tap and during a sustained press.
 *
 * Put this before a clip and a click, because a highlight must shrink
 * with its button.
 *
 * @return Modifier that scales a control when motion is enabled.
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
