package io.github.shuretokki.sonnet.reader

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.ButtonLook
import io.github.shuretokki.sonnet.design.ButtonSize
import io.github.shuretokki.sonnet.design.Fade
import io.github.shuretokki.sonnet.design.IconSize
import io.github.shuretokki.sonnet.design.SonnetButton
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.design.pressQuiet
import io.github.shuretokki.sonnet.design.pressRow
import io.github.shuretokki.sonnet.shared.Dimens

private val RING_SIZE = 64.dp
private val ARROW_SIZE = 40.dp
private val NEXT_INSET = 20.dp
private val END_GAP = 48.dp
private val JOIN_GAP = 104.dp

/**
 * Ways on from a chapter.
 *
 * @property next Name of a next chapter. Empty when it sits on another
 *   list page, null after a last chapter.
 */
internal data class Ways(val next: String?, val hasPrevious: Boolean)

internal class EndCallbacks(
    val onMove: (Int) -> Unit,
    val onChapters: () -> Unit
)

/** Close a chapter and offer what comes next. */
@Composable
internal fun ChapterEnd(
    chapter: ReadyChapter,
    ways: Ways,
    pull: PullState?,
    callbacks: EndCallbacks,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxWidth()
        .padding(start = NEXT_INSET, end = Dimens.spaceMd)
        .padding(top = END_GAP),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    val next = ways.next?.chapterName()
    val links = @Composable { color: Color ->
        EndLinks(ways, callbacks, color)
    }
    val soft = SonnetTheme.colors.textSoft
    when {
        next == null -> {
            EndNote(chapter.endLabel())
            links(soft)
        }

        pull == null -> NextCard(next, { callbacks.onMove(1) }, links)

        else -> {
            PullRing(next, pull) { callbacks.onMove(1) }
            links(soft)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun ReadyChapter.endLabel() = heading.number?.let {
    stringResource(R.string.end_of_numbered, it)
} ?: stringResource(R.string.end_of_chapter)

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
    SonnetButton(
        stringResource(label),
        onClick,
        look = ButtonLook.Plain,
        size = ButtonSize.Compact
    )

@Composable
private fun EndNote(text: String) = Text(
    text,
    color = SonnetTheme.colors.textSoft,
    style = SonnetTheme.text.label
)

@Composable
@ReadOnlyComposable
private fun ChapterName.label() = number?.let {
    stringResource(R.string.chapter_number, it)
}

@Composable
private fun NextCard(
    next: ChapterName,
    onClick: () -> Unit,
    links: @Composable (Color) -> Unit
) = Column(
    Modifier.fillMaxWidth().clip(SonnetTheme.shapes.large)
        .background(SonnetTheme.colors.hero)
        .outlined(SonnetTheme.shapes.large)
) {
    NextRow(next, onClick)
    Box(Modifier.padding(start = Dimens.spaceSm)) {
        links(SonnetTheme.colors.onHero.copy(alpha = Fade.SOFT))
    }
}

@Composable
private fun NextRow(next: ChapterName, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth()
        .pressQuiet(SonnetTheme.shapes.large, onClick = onClick)
        .pressFeedback().padding(
            start = Dimens.spaceMd,
            end = Dimens.spaceMd
        )
        .padding(top = Dimens.spaceTile),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    val soft = c.onHero.copy(alpha = Fade.SOFT)
    Column(Modifier.weight(1f)) {
        val up = stringResource(R.string.up_next)
        Text(
            listOfNotNull(up, next.label()).joinToString(" · "),
            color = soft,
            style = SonnetTheme.text.label
        )
        Text(
            next.name.ifEmpty { stringResource(R.string.next_chapter) },
            color = c.onHero,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.heading
        )
    }
    NextArrow()
}

@Composable
private fun NextArrow() {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        Modifier.size(ARROW_SIZE)
            .background(Color.White, CircleShape),
        Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ph_caret_right_bold),
            null,
            Modifier.size(IconSize.medium).scale(
                if (rtl) -1f else 1f,
                1f
            ),
            Color.Black
        )
    }
}

@Composable
private fun PullRing(
    next: ChapterName,
    pull: PullState,
    onClick: () -> Unit
) = Column(
    Modifier.clip(SonnetTheme.shapes.large)
        .pressRow(
            stringResource(R.string.next_chapter),
            onClick = onClick
        ).padding(Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceXs),
    Alignment.CenterHorizontally
) {
    val c = SonnetTheme.colors
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            { pull.share },
            Modifier.size(RING_SIZE),
            color = c.action,
            trackColor = c.raised
        )
        Icon(
            painterResource(R.drawable.ph_caret_down),
            null,
            Modifier.size(IconSize.large).scale(1f, -1f),
            c.action
        )
    }
    val ready = pull.share == 1f
    EndNote(
        stringResource(
            if (ready) R.string.release_for else R.string.pull_for
        )
    )
    Text(
        next.name.ifEmpty { stringResource(R.string.next_chapter) },
        color = c.text,
        textAlign = TextAlign.Center,
        style = SonnetTheme.text.heading
    )
}

/** Mark where one chapter runs into a next one. */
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
    val line = SonnetTheme.colors.raised
    HorizontalDivider(Modifier.weight(1f), color = line)
    EndNote(
        next.heading.label() ?: stringResource(R.string.next_chapter)
    )
    HorizontalDivider(Modifier.weight(1f), color = line)
}
