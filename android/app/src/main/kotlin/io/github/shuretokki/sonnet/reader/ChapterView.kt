package io.github.shuretokki.sonnet.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.EmptyNotice
import io.github.shuretokki.sonnet.design.SonnetDivider
import io.github.shuretokki.sonnet.design.SonnetTheme
import io.github.shuretokki.sonnet.design.keyedItemsIndexed
import io.github.shuretokki.sonnet.design.rememberFontFamily
import io.github.shuretokki.sonnet.shared.Dimens

private val FIRST_LINE_INSET = 116.dp
private const val HUNDREDTHS = 100f
private const val HEADING_SCALE = 1.3f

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
        PaddingValues(top = FIRST_LINE_INSET, bottom = endInset),
        verticalArrangement = EndAtBottom
    ) {
        for ((i, chapter) in chapters.withIndex()) {
            item(chapter.path.text) {
                ChapterTitle(chapter, text.novel, settings, style)
            }
            blocks(chapter, settings, style)
            item("${chapter.path.text} end") {
                if (chapter.blocks.isEmpty()) EmptyChapter()
                chapters.getOrNull(i + 1)?.let { ChapterJoin(it) }
                    ?: ChapterEnd(chapter, text.ways, pull, callbacks)
            }
        }
    }
}

/** Keep an ending at its place below a chapter shorter than a page. */
private object EndAtBottom : Arrangement.Vertical {
    override fun Density.arrange(
        totalSize: Int,
        sizes: IntArray,
        outPositions: IntArray
    ) {
        var top = 0
        for ((i, height) in sizes.withIndex()) {
            outPositions[i] = top
            top += height
        }
        if (sizes.isNotEmpty()) {
            outPositions[sizes.lastIndex] = totalSize - sizes.last()
        }
    }
}

/** Space that lets an ending rest where reading controls sit. */
@OptIn(ExperimentalLayoutApi::class)
private val endInset
    @Composable get() = Dimens.spaceMd +
        WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues()
            .calculateBottomPadding()

private fun Modifier.pulls(pull: PullState?) =
    if (pull == null) this else nestedScroll(pull)

@Composable
private fun EmptyChapter() = EmptyNotice(
    R.drawable.ph_books,
    stringResource(R.string.empty_chapter),
    stringResource(R.string.empty_chapter_note)
)

internal fun LazyListScope.blocks(
    chapter: ReadyChapter,
    settings: ReaderSettings,
    style: TextStyle
) {
    val list = chapter.blocks
    // pages of a comic join into one strip.
    val comic = list.all { it is ChapterBlock.Picture }
    keyedItemsIndexed(
        list,
        { i, _ -> "${chapter.path.text} $i" }
    ) { _, block ->
        if (block is ChapterBlock.Picture) {
            val inset = Modifier.padding(
                settings.marginDp.dp,
                Dimens.spaceSm
            ).clip(SonnetTheme.shapes.medium)
            ChapterPicture(block, if (comic) Modifier else inset)
        } else {
            Block(block, settings, style)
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
    val gap = Modifier.padding(
        side,
        (settings.textSizeSp * settings.paragraphSpacing / 2).dp
    )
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
            SonnetDivider(gap, color = SonnetTheme.colors.textSoft)

        is ChapterBlock.Picture -> Unit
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
internal fun readingStyle(settings: ReaderSettings) = TextStyle(
    color = SonnetTheme.colors.text,
    fontFamily = rememberFontFamily(settings.font),
    fontSize = settings.textSizeSp.sp,
    letterSpacing = (settings.letterSpacing / HUNDREDTHS).em,
    lineHeight = settings.lineSpacing.em,
    hyphens = Hyphens.Auto,
    lineBreak = LineBreak.Paragraph,
    textAlign = when (settings.edges) {
        ReaderAlignment.Start -> TextAlign.Start
        ReaderAlignment.Justified -> TextAlign.Justify
    }
)
