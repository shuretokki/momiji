package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

private val TITLE_INSET = 28.dp
private const val TITLE_SCALE = 1.45f
private const val TITLE_LINE_HEIGHT = 1.2f

/**
 * Show a centered book title or a web title with reading details.
 *
 * @param chapter Chapter name, number, and content for a time estimate.
 * @param novel Novel name for web layout, empty to hide that label.
 * @param settings Reader layout and side margins.
 * @param style Base text style for this chapter's title.
 */
@Composable
internal fun ChapterTitle(
    chapter: ReadyChapter,
    novel: String,
    settings: ReaderSettings,
    style: TextStyle
) {
    val side = settings.marginDp.dp
    val gap = Arrangement.spacedBy(Dimens.spaceSm)
    val number = chapter.heading.number?.let {
        stringResource(R.string.chapter_number, it)
    }
    if (settings.layout == ReaderLayout.Book) {
        Column(
            Modifier.fillMaxWidth().padding(side, TITLE_INSET),
            gap,
            Alignment.CenterHorizontally
        ) {
            TitleNote(number)
            TitleName(chapter, style, TextAlign.Center)
        }
        return
    }
    val time = remember(chapter) { chapter.minutesLeft() }?.let {
        stringResource(R.string.minutes, it)
    }
    Column(Modifier.fillMaxWidth().padding(side, Dimens.spaceMd), gap) {
        TitleNote(novel)
        TitleName(chapter, style, TextAlign.Start)
        TitleNote(listOfNotNull(number, time).joinToString(" · "))
    }
}

@Composable
private fun TitleNote(text: String?) {
    if (text.isNullOrEmpty()) return
    Text(
        text,
        color = SonnetTheme.colors.textSoft,
        style = SonnetTheme.text.label
    )
}

@Composable
private fun TitleName(
    chapter: ReadyChapter,
    style: TextStyle,
    align: TextAlign
) = Text(
    chapter.heading.name,
    Modifier.semantics { heading() },
    style = style.copy(
        fontSize = style.fontSize * TITLE_SCALE,
        fontWeight = FontWeight.SemiBold,
        lineHeight = TITLE_LINE_HEIGHT.em,
        textAlign = align
    )
)
