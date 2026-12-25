package io.github.shuretokki.sonnet.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale
import androidx.navigation3.runtime.NavEntry
import io.github.shuretokki.sonnet.design.LocalSharedCover

internal const val COVER_ROUTE_KEY = "sonnet.cover-route"

private const val PAGE_FADE_MS = 300
private const val PAGE_LEAVE_MS = 120

internal val NavEntry<*>.coverRoute get() = metadata[COVER_ROUTE_KEY]

internal fun isNovelMotion(
    from: Any?,
    to: Any?,
    pop: Boolean
): Boolean {
    val src = (if (pop) to else from) as? SourcePage
    val novel = (if (pop) from else to) as? NovelPage
    return src != null && src.source == novel?.source
}

internal fun AnimatedContentTransitionScope<*>.novelFade(
    pop: Boolean,
    predictive: Boolean
): ContentTransform {
    val curve = if (predictive) LinearEasing else FastOutSlowInEasing
    val fade = tween<Float>(
        if (pop) PAGE_LEAVE_MS else PAGE_FADE_MS,
        easing = curve
    )
    return if (pop) {
        EnterTransition.None togetherWith fadeOut(fade)
    } else {
        fadeIn(fade) togetherWith
            ExitTransition.KeepUntilTransitionsFinished
    }
}

@Composable
internal fun CoverTransitions(content: @Composable () -> Unit) {
    val ctx = rememberCoroutineScope().coroutineContext
    val scale = ctx[MotionDurationScale]
    SharedTransitionLayout {
        val scope = this.takeUnless { scale?.scaleFactor == 0f }
        CompositionLocalProvider(
            LocalSharedCover provides scope,
            content = content
        )
    }
}
