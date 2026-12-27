package io.github.shuretokki.sonnet.reader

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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.PressRow
import io.github.shuretokki.sonnet.design.PressRowLayout
import io.github.shuretokki.sonnet.design.ProgressRing
import io.github.shuretokki.sonnet.design.RowPress
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

private val RING_SIZE_DP = 64.dp
private const val COMIC_TRACK_ALPHA = 0.4f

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
    Modifier.width(IntrinsicSize.Max).clip(SonnetTheme.shapes.large),
    PressRowLayout(PaddingValues(Dimens.spaceMd)),
    RowPress(stringResource(R.string.next_chapter))
) {
    val c = SonnetTheme.colors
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
    Box(contentAlignment = Alignment.Center) {
        ProgressRing(
            { pull.share },
            Modifier.size(RING_SIZE_DP),
            color = ink.action,
            trackColor = ink.track
        )
        Icon(
            painterResource(R.drawable.ph_caret_down),
            null,
            Modifier.size(IconSize.large).scale(1f, -1f),
            ink.action
        )
    }
    val ready = pull.isFull
    val label = if (ready) R.string.release_for else R.string.pull_for
    EndNote(stringResource(label), ink.note)
    Text(
        next.name.ifEmpty { stringResource(R.string.next_chapter) },
        color = ink.title,
        textAlign = TextAlign.Center,
        style = SonnetTheme.text.heading
    )
}
