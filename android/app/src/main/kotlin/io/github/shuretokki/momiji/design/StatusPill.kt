package io.github.shuretokki.momiji.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.shared.Dimens

/**
 * Show pull progress, active refresh, or a refresh result in a capsule.
 *
 * Uses a still indicator when motion is off. A nonempty announcement
 * goes to a screen reader through a polite live region.
 *
 * @param status Label, mark, and announcement, or null to hide.
 * @param modifier Layout for this capsule's container.
 */
@Composable
internal fun StatusPill(
    status: PillStatus?,
    modifier: Modifier = Modifier
) = Box(modifier, contentAlignment = Alignment.Center) {
    val ctx = rememberCoroutineScope().coroutineContext
    val moves = ctx[MotionDurationScale]?.scaleFactor != 0f
    SpokenStatus(status?.announcement.orEmpty())
    if (moves) {
        AnimatedPill(status)
    } else if (status != null) {
        PillBody(status, moves)
    }
}

internal data class PillStatus(
    val text: String,
    val mark: PillMark,
    val announcement: String = if (mark is PillMark.Pull) "" else text
)

internal sealed interface PillMark {
    data class Pull(val share: () -> Float) : PillMark

    data object Busy : PillMark

    data object Found : PillMark

    data object Failed : PillMark

    data object Quiet : PillMark
}

private const val STILL_RING_SHARE = 0.75f
private const val SLIDE_DIVISOR = 4

@Composable
private fun AnimatedPill(status: PillStatus?) {
    var last by remember { mutableStateOf(status) }
    SideEffect { if (status != null) last = status }
    AnimatedVisibility(
        status != null,
        enter = fadeIn(menuFadeSpring) +
            slideInVertically { -it / SLIDE_DIVISOR },
        exit = fadeOut(menuFadeSpring) +
            slideOutVertically { -it / SLIDE_DIVISOR }
    ) {
        val shown = status ?: last
        if (shown != null) PillBody(shown, moving = true)
    }
}

@Composable
private fun PillBody(status: PillStatus, moving: Boolean) {
    val size = if (moving) {
        Modifier.animateContentSize(foldSpring, Alignment.Center)
    } else {
        Modifier
    }
    Row(
        Modifier.clearAndSetSemantics {}
            .surface(CircleShape, MomijiTheme.colors.card)
            .then(size).padding(Dimens.spaceSm, Dimens.spaceXs),
        Arrangement.spacedBy(Dimens.spaceXs),
        Alignment.CenterVertically
    ) {
        PillIcon(status.mark, moving)
        Text(
            status.text,
            color = MomijiTheme.colors.text,
            style = MomijiTheme.text.note,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PillIcon(mark: PillMark, moving: Boolean) {
    val c = MomijiTheme.colors
    val mod = Modifier.size(IconSize.medium)
    when (mark) {
        is PillMark.Pull -> ProgressRing(
            mark.share,
            mod,
            LineSize.thick
        )

        PillMark.Busy -> if (moving) {
            Spinner(color = c.action)
        } else {
            ProgressRing({ STILL_RING_SHARE }, mod, LineSize.thick)
        }

        PillMark.Found -> Icon(
            painterResource(R.drawable.solar_check),
            null,
            mod,
            c.action
        )

        PillMark.Failed -> Icon(
            painterResource(R.drawable.solar_danger_circle),
            null,
            mod,
            c.warning
        )

        PillMark.Quiet -> Unit
    }
}
