package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.outlined
import io.github.shuretokki.sonnet.design.pressFeedback
import io.github.shuretokki.sonnet.shared.Dimens

private const val NOTE_ALPHA = 0.78f
private val END_GAP = 104.dp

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
        .padding(start = Dimens.spaceMd, end = Dimens.spaceMd)
        .padding(top = END_GAP),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterHorizontally
) {
    val number = chapter.heading.number
    EndNote(
        if (number == null) {
            stringResource(R.string.end_of_chapter)
        } else {
            stringResource(R.string.end_of_numbered, number)
        }
    )
    ways.next?.let { next ->
        if (pull == null) {
            NextCard(next.chapterName()) { callbacks.onMove(1) }
        } else {
            PullRing(next.chapterName(), pull) { callbacks.onMove(1) }
        }
    }
    Row {
        if (ways.hasPrevious) {
            TextButton({ callbacks.onMove(-1) }) {
                EndNote(stringResource(R.string.previous_chapter))
            }
        }
        TextButton(callbacks.onChapters) {
            EndNote(stringResource(R.string.all_chapters))
        }
    }
}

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
private fun NextCard(next: ChapterName, onClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(SonnetTheme.shapes.large)
        .background(SonnetTheme.colors.hero)
        .outlined(SonnetTheme.shapes.large)
        .clickable(role = Role.Button, onClick = onClick)
        .pressFeedback().padding(20.dp, Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceMd),
    Alignment.CenterVertically
) {
    val c = SonnetTheme.colors
    val soft = c.onHero.copy(alpha = NOTE_ALPHA)
    Column(Modifier.weight(1f)) {
        val note = SonnetTheme.text.label
        Text(
            stringResource(R.string.up_next),
            color = soft,
            style = note
        )
        Text(
            next.name.ifEmpty { stringResource(R.string.next_chapter) },
            color = c.onHero,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = SonnetTheme.text.heading
        )
        next.label()?.let { Text(it, color = soft, style = note) }
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        Modifier.size(46.dp).background(Color.White, CircleShape),
        Alignment.Center
    ) {
        Icon(
            painterResource(R.drawable.ph_caret_right_bold),
            null,
            Modifier.size(20.dp).scale(if (rtl) -1f else 1f, 1f),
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
        .clickable(
            onClickLabel = stringResource(R.string.next_chapter),
            role = Role.Button,
            onClick = onClick
        ).padding(Dimens.spaceMd),
    Arrangement.spacedBy(Dimens.spaceXs),
    Alignment.CenterHorizontally
) {
    val c = SonnetTheme.colors
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            { pull.share },
            Modifier.size(64.dp),
            color = c.action,
            trackColor = c.raised
        )
        Icon(
            painterResource(R.drawable.ph_caret_down),
            null,
            Modifier.size(22.dp).scale(1f, -1f),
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
        top = END_GAP,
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
