package io.github.shuretokki.momiji.reader

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.ButtonLook
import io.github.shuretokki.momiji.design.ButtonSize
import io.github.shuretokki.momiji.design.IconSize
import io.github.shuretokki.momiji.design.MomijiButton
import io.github.shuretokki.momiji.design.MomijiDivider
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.mirrorInRtl
import io.github.shuretokki.momiji.design.pressFeedback
import io.github.shuretokki.momiji.design.pressQuiet
import io.github.shuretokki.momiji.design.surface
import io.github.shuretokki.momiji.reader.comic.comicEndSurface
import io.github.shuretokki.momiji.shared.Dimens

private val ARROW_SIZE = 40.dp
private val NEXT_INSET = 20.dp
private val END_GAP = 48.dp
private val COMIC_END_GAP_DP = 32.dp
private val JOIN_GAP = 104.dp

/**
 * Describe navigation available from a chapter ending.
 *
 * @property next Name of a next chapter. Empty when it sits on another
 *     list page, null after a last chapter.
 * @property hasPrevious Whether a previous chapter is reachable.
 */
internal data class Ways(val next: String?, val hasPrevious: Boolean)

internal class EndCallbacks(
    val onMove: (Int) -> Unit,
    val onChapters: () -> Unit
)

/**
 * Close a chapter and offer what comes next.
 *
 * @param chapter Chapter whose ending is visible.
 * @param ways Available next and previous chapter destinations.
 * @param pull Pull progress, or null to offer a next chapter card
 *     when another chapter exists.
 * @param callbacks Actions to move between chapters or open a list.
 * @param modifier Layout for this ending and its navigation links.
 */
@Composable
internal fun ChapterEnd(
    chapter: ReadyChapter,
    ways: Ways,
    pull: PullState?,
    callbacks: EndCallbacks,
    modifier: Modifier = Modifier
) = Column(
    modifier.endPadding(chapter.isComic),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    val next = ways.next?.chapterName()
    if (next != null && pull == null) {
        NextCard(next, { callbacks.onMove(1) }, chapter.isComic) {
            EndLinks(ways, callbacks, MomijiTheme.colors.onHero)
        }
    } else {
        EndOptions(chapter, ways, next, pull, callbacks)
    }
}

@Composable
private fun Modifier.endPadding(comic: Boolean): Modifier {
    val side = if (comic) {
        windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
        )
    } else {
        this
    }
    return side.fillMaxWidth()
        .padding(start = NEXT_INSET, end = Dimens.spaceMd)
        .padding(top = if (comic) COMIC_END_GAP_DP else END_GAP)
}

@Composable
private fun EndLinks(
    ways: Ways,
    callbacks: EndCallbacks,
    color: Color
) = CompositionLocalProvider(LocalContentColor provides color) {
    Row {
        if (ways.hasPrevious) {
            EndLink(R.string.previous_chapter) { callbacks.onMove(-1) }
        }
        EndLink(R.string.all_chapters, callbacks.onChapters)
    }
}

@Composable
private fun EndLink(@StringRes label: Int, onClick: () -> Unit) =
    MomijiButton(
        stringResource(label),
        onClick,
        look = ButtonLook.Plain,
        size = ButtonSize.Compact
    )

@Composable
private fun EndOptions(
    chapter: ReadyChapter,
    ways: Ways,
    next: ChapterName?,
    pull: PullState?,
    callbacks: EndCallbacks
) {
    val comic = chapter.isComic
    val mod = if (comic) {
        Modifier.surface(MomijiTheme.shapes.large, comicEndSurface)
            .padding(horizontal = Dimens.spaceSm)
            .padding(top = Dimens.spaceSm)
    } else {
        Modifier
    }
    val c = MomijiTheme.colors
    val ink = if (comic) c.onHero else c.textSoft
    Column(mod, horizontalAlignment = Alignment.CenterHorizontally) {
        if (next != null && pull != null) {
            PullRing(next, pull, comic) { callbacks.onMove(1) }
        } else {
            EndNote(chapter.endLabel(), ink)
        }
        EndLinks(ways, callbacks, ink)
    }
}

@Composable
@ReadOnlyComposable
private fun ReadyChapter.endLabel() = heading.number?.let {
    stringResource(R.string.end_of_numbered, it)
} ?: stringResource(R.string.end_of_chapter)

/**
 * Draw a short cue alongside navigation at a chapter boundary.
 *
 * @param text Localized note or pull instruction to display.
 * @param color Text color suited to its surrounding surface.
 */
@Composable
internal fun EndNote(
    text: String,
    color: Color = MomijiTheme.colors.textSoft
) = Text(
    text,
    color = color,
    style = MomijiTheme.text.label
)

/**
 * Offer a tappable next chapter preview with a generic title fallback.
 *
 * @param next Next chapter's name and optional number.
 * @param onClick Opens that chapter when selected.
 */
@Composable
internal fun NextRow(next: ChapterName, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth()
        .pressQuiet(MomijiTheme.shapes.large, onClick = onClick)
        .pressFeedback().padding(
            start = Dimens.spaceMd,
            end = Dimens.spaceMd
        )
        .padding(top = Dimens.spaceTile),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    val c = MomijiTheme.colors
    Column(Modifier.weight(1f)) {
        val up = stringResource(R.string.up_next)
        Text(
            listOfNotNull(up, next.label()).joinToString(" · "),
            color = c.onHero,
            style = MomijiTheme.text.label
        )
        Text(
            next.name.ifEmpty { stringResource(R.string.next_chapter) },
            color = c.onHero,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MomijiTheme.text.heading
        )
    }
    Box(
        Modifier.size(ARROW_SIZE)
            .background(Color.White, CircleShape),
        Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.solar_alt_arrow_right),
            null,
            Modifier.size(IconSize.medium).mirrorInRtl(),
            Color.Black
        )
    }
}

@Composable
@ReadOnlyComposable
private fun ChapterName.label() = number?.let {
    stringResource(R.string.chapter_number, it)
}

/**
 * Mark where one chapter runs into a next one.
 *
 * @param next Appended chapter whose number labels this boundary,
 *     when available.
 */
@Composable
internal fun ChapterJoin(next: ReadyChapter) = Row(
    Modifier.fillMaxWidth().padding(
        start = Dimens.spaceMd,
        top = JOIN_GAP,
        end = Dimens.spaceMd
    ),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    val line = MomijiTheme.colors.raised
    MomijiDivider(Modifier.weight(1f), color = line)
    EndNote(
        next.heading.label() ?: stringResource(R.string.next_chapter)
    )
    MomijiDivider(Modifier.weight(1f), color = line)
}
