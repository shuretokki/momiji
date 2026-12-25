package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.rememberFontFamily
import io.github.shuretokki.sonnet.shared.Dimens

private const val HEADING_SCALE = 1.3f
private const val INDENT_EM = 1.5f

// paragraphs without a gap need full height on first and last lines.
private val evenLines = LineHeightStyle(
    LineHeightStyle.Alignment.Center,
    LineHeightStyle.Trim.None
)

/**
 * Loaded text and what surrounds it.
 *
 * @property novel Name of its novel.
 */
internal data class ReadingText(
    val strip: Strip,
    val ways: Ways,
    val novel: String
)

@Composable
internal fun ChapterView(
    text: ReadingText,
    settings: ReaderSettings,
    place: LazyListState,
    callbacks: EndCallbacks
) {
    val style = readingStyle(settings)
    val chapters = text.strip.chapters
    val pulls =
        settings.ending == ChapterEnding.Pull && text.ways.next != null
    val pull = rememberPull(chapters.first().path) {
        callbacks.onMove(1)
    }.takeIf { pulls }
    LazyColumn(
        Modifier.fillMaxSize().pulls(pull),
        place,
        PaddingValues(top = 116.dp, bottom = 200.dp)
    ) {
        for ((i, chapter) in chapters.withIndex()) {
            item(chapter.path) {
                ChapterTitle(chapter, text.novel, settings, style)
            }
            blocks(chapter, settings, style)
            item("${chapter.path} end") {
                if (chapter.blocks.isEmpty()) EmptyChapter()
                chapters.getOrNull(i + 1)?.let { ChapterJoin(it) }
                    ?: ChapterEnd(chapter, text.ways, pull, callbacks)
            }
        }
    }
}

private fun Modifier.pulls(pull: PullState?) =
    if (pull == null) this else nestedScroll(pull)

@Composable
private fun EmptyChapter() = EmptyNotice(
    R.drawable.ph_books,
    stringResource(R.string.empty_chapter),
    stringResource(R.string.empty_chapter_note)
)

private fun LazyListScope.blocks(
    chapter: ReadyChapter,
    settings: ReaderSettings,
    style: TextStyle
) {
    val list = chapter.blocks
    // pages of a comic join into one strip.
    val comic = list.all { it is ChapterBlock.Picture }
    itemsIndexed(list, { i, _ -> "${chapter.path} $i" }) { i, block ->
        if (block is ChapterBlock.Picture) {
            val inset = Modifier.padding(
                settings.marginDp.dp,
                Dimens.spaceSm
            ).clip(SonnetTheme.shapes.medium)
            ChapterPicture(block, if (comic) Modifier else inset)
        } else {
            val after = list.getOrNull(i - 1) is ChapterBlock.Paragraph
            Block(block, settings, style, Lead(i == 0, after))
        }
    }
}

/** What comes before a paragraph. */
private data class Lead(val opens: Boolean, val followsText: Boolean)

@Composable
private fun Block(
    block: ChapterBlock,
    settings: ReaderSettings,
    style: TextStyle,
    lead: Lead
) {
    val side = settings.marginDp.dp
    val gap = Modifier.padding(side, (settings.textSizeSp / 2).dp)
    when (block) {
        is ChapterBlock.Paragraph ->
            Paragraph(
                marked(block.text, settings),
                settings,
                style,
                lead
            )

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

        is ChapterBlock.Picture -> Unit
    }
}

@Composable
private fun Paragraph(
    text: AnnotatedString,
    settings: ReaderSettings,
    style: TextStyle,
    lead: Lead
) {
    val side = settings.marginDp.dp
    if (settings.layout == ReaderLayout.Book) {
        val indent = if (lead.followsText) INDENT_EM else 0f
        Text(
            text,
            Modifier.fillMaxWidth().padding(horizontal = side),
            style = style.copy(
                lineHeightStyle = evenLines,
                textIndent = TextIndent(indent.em)
            )
        )
        return
    }
    val gap = Modifier.padding(side, (settings.textSizeSp / 2).dp)
    if (lead.opens && text.firstOrNull()?.isLetter() == true) {
        DropCap(text, style, gap)
    } else {
        Text(text, gap, style = style)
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
private fun readingStyle(settings: ReaderSettings) = TextStyle(
    color = SonnetTheme.colors.text,
    fontFamily = rememberFontFamily(settings.font),
    fontSize = settings.textSizeSp.sp,
    lineHeight = settings.lineSpacing.em,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph,
    textAlign = when (settings.edges) {
        ReaderAlignment.Start -> TextAlign.Start
        ReaderAlignment.Justified -> TextAlign.Justify
    }
)
