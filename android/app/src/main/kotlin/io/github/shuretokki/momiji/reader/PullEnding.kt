package io.github.shuretokki.momiji.reader

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.PressRow
import io.github.shuretokki.momiji.design.PressRowLayout
import io.github.shuretokki.momiji.design.ProgressRing
import io.github.shuretokki.momiji.design.RowPress
import io.github.shuretokki.momiji.design.menuSpring
import io.github.shuretokki.momiji.shared.Dimens

private val RING_SIZE_DP = 64.dp
private const val ICON_VIEWPORT = 24f
private const val ICON_STROKE = 1.5f
private const val HALF_TURN = 180f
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
    val note = if (pull.isFull) {
        R.string.release_for
    } else {
        R.string.pull_for
    }
    EndNote(stringResource(note), ink.note)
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
        PullGlyph(ready, pull.motionEnabled, ink.action)
    }
}

@Composable
private fun PullGlyph(ready: Boolean, motion: Boolean, color: Color) {
    val target = if (ready) 1f else 0f
    val progress = animateFloatAsState(
        target,
        menuSpring,
        label = "Pull check"
    )
    Canvas(Modifier.size(IconSize.large)) {
        val t = if (motion) progress.value else target
        val unit = size.minDimension / ICON_VIEWPORT
        // Turn the Solar chevron as its bend moves into the check.
        val left = Offset(5f, 9f + 4f * t) * unit
        val bend = Offset(12f - 3f * t, 15f + 2f * t) * unit
        val right = Offset(19f, 9f - 2f * t) * unit
        val width = ICON_STROKE * unit
        rotate(HALF_TURN * (1f - t)) {
            drawLine(color, left, bend, width, StrokeCap.Round)
            drawLine(color, bend, right, width, StrokeCap.Round)
        }
    }
}
