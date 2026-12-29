package io.github.shuretokki.momiji.reader

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.ProgressRing
import io.github.shuretokki.momiji.design.RowPress
import io.github.shuretokki.momiji.design.menuFadeSpring
import io.github.shuretokki.momiji.design.menuSpring
import io.github.shuretokki.momiji.shared.Dimens

private val RING_SIZE_DP = 64.dp
private const val COMIC_TRACK_ALPHA = 0.4f
private const val FULL_RING_SCALE = 1.08f

/**
 * Show pull progress and offer a tap to open a next chapter.
 *
 * @param next Next chapter's name, empty for a generic label.
 * @param pull Progress toward opening that chapter on release.
 * @param comic Whether colors must suit a comic ending surface.
 * @param onClick Opens a next chapter when a reader presses this row.
 */
@Composable
internal fun PullRing(
    next: ChapterName,
    pull: PullState,
    comic: Boolean,
    onClick: () -> Unit
) = PressRow(
    onClick,
    Modifier.width(IntrinsicSize.Max).clip(MomijiTheme.shapes.large),
    PressRowLayout(PaddingValues(Dimens.spaceMd)),
    RowPress(stringResource(R.string.next_chapter))
) {
    val c = MomijiTheme.colors
    val ink = if (comic) {
        val text = c.onHero
        val track = text.copy(alpha = COMIC_TRACK_ALPHA)
        PullColors(text, track, text, text)
    } else {
        PullColors(c.action, c.raised, c.textSoft, c.text)
    }
    PullContent(next, pull, ink)
}

private data class PullColors(
    val action: Color,
    val track: Color,
    val note: Color,
    val title: Color
)

@Composable
private fun PullContent(
    next: ChapterName,
    pull: PullState,
    ink: PullColors
) = Column(
    verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    PullMark(pull, ink)
    PullNote(pull, ink.note)
    Text(
        next.name.ifEmpty { stringResource(R.string.next_chapter) },
        color = ink.title,
        textAlign = TextAlign.Center,
        style = MomijiTheme.text.heading
    )
}

@Composable
private fun PullMark(pull: PullState, ink: PullColors) {
    val ready = pull.isFull
    val zoom = animateFloatAsState(
        if (ready && pull.motionEnabled) FULL_RING_SCALE else 1f,
        menuSpring,
        label = "Pull ring scale"
    )
    Box(contentAlignment = Alignment.Center) {
        ProgressRing(
            { pull.share },
            Modifier.size(RING_SIZE_DP).graphicsLayer {
                scaleX = zoom.value
                scaleY = zoom.value
            },
            color = ink.action,
            trackColor = ink.track
        )
        val icon = if (ready) {
            R.drawable.solar_check
        } else {
            R.drawable.solar_alt_arrow_down
        }
        Icon(
            painterResource(icon),
            null,
            Modifier.size(IconSize.large).scale(
                1f,
                if (ready) 1f else -1f
            ),
            ink.action
        )
    }
}

@Composable
private fun PullNote(pull: PullState, ink: Color) {
    val label = stringResource(
        if (pull.isFull) R.string.release_for else R.string.pull_for
    )
    if (pull.motionEnabled) {
        Crossfade(
            label,
            Modifier.clearAndSetSemantics {
                text = AnnotatedString(label)
            },
            menuFadeSpring,
            label = "Pull instruction"
        ) { EndNote(it, ink) }
    } else {
        EndNote(label, ink)
    }
}
