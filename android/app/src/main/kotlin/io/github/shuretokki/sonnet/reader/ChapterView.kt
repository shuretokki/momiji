package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.appearance.Style
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.SonnetText
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.shared.Dimens

private const val HEADING_SCALE = 1.3f
private const val TITLE_SCALE = 1.6f
private const val TITLE_LINE_HEIGHT = 1.2f

internal data class ReadyChapter(
    val title: String,
    val blocks: List<ChapterBlock>,
    val hasNext: Boolean
)

@Composable
internal fun ChapterView(
    chapter: ReadyChapter,
    settings: ReaderSettings,
    place: LazyListState,
    onNext: () -> Unit
) {
    val style = readingStyle(settings)
    LazyColumn(
        Modifier.fillMaxSize(),
        place,
        PaddingValues(top = 116.dp, bottom = 200.dp)
    ) {
        item {
            Text(
                chapter.title,
                Modifier.padding(settings.marginDp.dp, Dimens.spaceMd)
                    .semantics { heading() },
                style = style.copy(
                    fontSize = style.fontSize * TITLE_SCALE,
                    lineHeight = TITLE_LINE_HEIGHT.em,
                    textAlign = TextAlign.Start
                )
            )
        }
        items(chapter.blocks) { Block(it, settings, style) }
        item { ChapterEnd(chapter, onNext) }
    }
}

@Composable
private fun ChapterEnd(chapter: ReadyChapter, onNext: () -> Unit) {
    if (chapter.blocks.isEmpty()) {
        EmptyNotice(
            R.drawable.ph_books,
            stringResource(R.string.empty_chapter),
            stringResource(R.string.empty_chapter_note)
        )
    } else if (chapter.hasNext) {
        Button(
            onNext,
            Modifier.fillMaxWidth().padding(Dimens.spaceMd)
        ) {
            Text(stringResource(R.string.next_chapter))
        }
    }
}

@Composable
private fun Block(
    block: ChapterBlock,
    settings: ReaderSettings,
    style: TextStyle
) {
    val side = settings.marginDp.dp
    val gap = Modifier.padding(side, (settings.textSizeSp / 2).dp)
    when (block) {
        is ChapterBlock.Paragraph ->
            Text(marked(block.text, settings), gap, style = style)

        is ChapterBlock.Quote -> Text(
            marked(block.text, settings),
            gap.padding(start = Dimens.spaceMd),
            style = style.copy(fontStyle = FontStyle.Italic)
        )

        is ChapterBlock.Heading -> Text(
            block.text,
            gap.semantics { heading() },
            style = style.copy(
                fontSize = style.fontSize * HEADING_SCALE,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Start
            )
        )

        ChapterBlock.Separator ->
            HorizontalDivider(gap, color = SonnetTheme.colors.textSoft)

        is ChapterBlock.Picture -> AsyncImage(
            block.url,
            contentDescription = null,
            Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth
        )
    }
}

@Composable
private fun marked(text: AnnotatedString, settings: ReaderSettings) =
    remember(text, settings.boldWordStarts) {
        if (settings.boldWordStarts) text.withBoldStarts() else text
    }

private fun AnnotatedString.withBoldStarts() = buildAnnotatedString {
    append(this@withBoldStarts)
    val bold = SpanStyle(fontWeight = FontWeight.Bold)
    for (part in wordStarts(text)) {
        addStyle(bold, part.first, part.last + 1)
    }
}

@Composable
private fun readingStyle(settings: ReaderSettings): TextStyle {
    val family = remember(settings.font) {
        when (settings.font) {
            ReaderFont.Inter -> SonnetText(Style.Crisp).typeface
            ReaderFont.Outfit -> SonnetText(Style.Soft).typeface
            ReaderFont.Serif -> FontFamily.Serif
        }
    }
    return TextStyle(
        color = SonnetTheme.colors.text,
        fontFamily = family,
        fontSize = settings.textSizeSp.sp,
        lineHeight = settings.lineSpacing.em,
        textAlign = when (settings.alignment) {
            ReaderAlignment.Start -> TextAlign.Start
            ReaderAlignment.Justified -> TextAlign.Justify
        }
    )
}
