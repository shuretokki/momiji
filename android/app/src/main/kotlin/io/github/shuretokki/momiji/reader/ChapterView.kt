package io.github.shuretokki.momiji.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.EmptyNotice
import io.github.shuretokki.momiji.design.MomijiDivider
import io.github.shuretokki.momiji.design.MomijiTheme
import io.github.shuretokki.momiji.design.keyedItemsIndexed
import io.github.shuretokki.momiji.design.rememberFontFamily
import io.github.shuretokki.momiji.reader.comic.ComicEnding
import io.github.shuretokki.momiji.reader.comic.ComicGestures
import io.github.shuretokki.momiji.reader.comic.ComicPages
import io.github.shuretokki.momiji.reader.comic.ComicZoom
import io.github.shuretokki.momiji.reader.comic.TiledPicture
import io.github.shuretokki.momiji.reader.comic.comicGestures
import io.github.shuretokki.momiji.reader.comic.endingPictureIndex
import io.github.shuretokki.momiji.reader.comic.rememberComicEdge
import io.github.shuretokki.momiji.shared.Dimens
import io.github.shuretokki.momiji.source.LoadState

private val FIRST_LINE_INSET = 116.dp
private const val HUNDREDTHS = 100f
private const val HEADING_SCALE = 1.3f
private const val LOAD_AHEAD_SHARE = 0.8f

internal data class ReadingText(
    val state: ReaderState,
    val strip: Strip,
    val active: Boolean,
    val canZoomPictures: Boolean,
    val comic: ComicChapterLayout,
    val slideIn: Boolean,
    val onPull: () -> Unit
)

/**
 * Display loaded chapters in one scrolling list with an ending.
 *
 * @param text Loaded strip, reader state, and comic page availability.
 * @param settings Text styling and how to open another chapter.
 * @param place Scroll state shared with reader controls.
 * @param callbacks Actions for chapter navigation at an ending.
 * @param gestures Comic zoom and touch state for active content.
 */
@Composable
internal fun ChapterView(
    text: ReadingText,
    settings: ReaderSettings,
    place: LazyListState,
    callbacks: EndCallbacks,
    gestures: ComicGestures
) {
    val first = text.strip.chapters.first()
    val ways = text.state.ways
    val pull = rememberPull(text, settings.ending, gestures)
    val endingPictureIndex = remember(text.strip) {
        text.strip.endingPictureIndex()
    }
    val edge = rememberComicEdge(text.comic.pages, endingPictureIndex)
    val zoom = gestures.zoom
    val scroll = Modifier.pullArrival(text.slideIn)
        .chapterScroll(text, place, gestures, pull)
    val style = readingStyle(settings)
    LazyColumn(
        scroll,
        place,
        PaddingValues(
            top = if (first.isComic) 0.dp else FIRST_LINE_INSET,
            bottom = endInset
        ),
        verticalArrangement = if (endingPictureIndex == null) {
            EndAtBottom
        } else {
            Arrangement.Top
        }
    ) {
        chapterItems(text, settings, style) {
            if (it.isComic) {
                ComicEnding(edge, zoom, settings.comic.dimFraction) {
                    ChapterEnd(it, ways, pull, callbacks)
                }
            } else {
                ChapterEnd(it, ways, pull, callbacks)
            }
        }
    }
}

@Composable
private fun Modifier.chapterScroll(
    text: ReadingText,
    place: LazyListState,
    gestures: ComicGestures,
    pull: PullState?
): Modifier {
    val touch = if (text.active && text.canZoomPictures) {
        comicGestures(gestures, place, text.strip)
    } else {
        this
    }
    val list = touch.fillMaxSize()
    return if (pull == null) list else list.chapterPull(pull)
}

/**
 * Prepare a next chapter when visible items pass 80% of a loaded strip.
 *
 * @param state Current chapter, list status, and ending preference.
 * @param place Position of visible items in a strip.
 * @param actions Appends a chapter in Scroll mode or loads a chapter ahead.
 */
@Composable
internal fun LoadAhead(
    state: ReaderState,
    place: LazyListState,
    actions: ReaderActions
) = LaunchedEffect(
    place,
    state.listLoad,
    state.strip,
    state.settings?.ending
) {
    if (state.blocks !is LoadState.Ready) return@LaunchedEffect
    snapshotFlow {
        val info = place.layoutInfo
        val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
        last > info.totalItemsCount * LOAD_AHEAD_SHARE
    }.collect { near ->
        when {
            !near -> Unit

            state.settings?.ending == ChapterEnding.Scroll ->
                actions.extend()

            else -> actions.loadAhead()
        }
    }
}

/** Leave space for an ending above system navigation and controls. */
@OptIn(ExperimentalLayoutApi::class)
private val endInset
    @Composable get() = Dimens.spaceMd +
        WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues()
            .calculateBottomPadding()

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

private fun LazyListScope.chapterItems(
    text: ReadingText,
    settings: ReaderSettings,
    style: TextStyle,
    ending: @Composable (ReadyChapter) -> Unit
) {
    val chapters = text.strip.chapters
    var first = 0
    for ((i, chapter) in chapters.withIndex()) {
        item(chapter.path.text) {
            if (!chapter.isComic) {
                val novel = text.state.novelName
                ChapterTitle(chapter, novel, settings, style)
            }
        }
        val layout = text.comic.copy(firstItemIndex = first)
        blocks(chapter, settings, style, layout)
        first += chapter.itemCount
        item("${chapter.path.text} end") {
            if (chapter.blocks.isEmpty()) EmptyChapter()
            AfterChapter(chapter, chapters.getOrNull(i + 1), ending)
        }
    }
}

@Composable
private fun EmptyChapter() = EmptyNotice(
    R.drawable.solar_notebook_bookmark,
    stringResource(R.string.empty_chapter),
    stringResource(R.string.empty_chapter_note)
)

@Composable
private fun AfterChapter(
    chapter: ReadyChapter,
    next: ReadyChapter?,
    ending: @Composable (ReadyChapter) -> Unit
) = when {
    next == null -> ending(chapter)

    chapter.isComic && next.isComic ->
        Spacer(Modifier.heightIn(min = Dimens.spaceSm))

    else -> ChapterJoin(next)
}

/**
 * Add chapter body items with stable keys to a scrolling list.
 *
 * @param chapter Loaded chapter whose text and pictures to add.
 * @param settings Margins, spacing, and word emphasis for body text.
 * @param style Base typography for paragraphs, quotes, and headings.
 * @param comicLayout Comic page state and indices, or null to draw
 *     pictures without comic tiling.
 * @param original Matching chapter to show above translated text.
 */
internal fun LazyListScope.blocks(
    chapter: ReadyChapter,
    settings: ReaderSettings,
    style: TextStyle,
    comicLayout: ComicChapterLayout? = null,
    original: ReadyChapter? = null
) {
    val list = chapter.blocks
    // pages of a comic join into one strip.
    val comic = list.all { it is ChapterBlock.Picture }
    keyedItemsIndexed(
        list,
        { i, _ -> "${chapter.path.text} $i" }
    ) { i, block ->
        if (block is ChapterBlock.Picture && block.isComic &&
            comicLayout != null
        ) {
            val first = comicLayout.firstItemIndex
            val idx = first + FIRST_CHAPTER_BLOCK_INDEX + i
            TiledPicture(
                block,
                idx,
                comicLayout,
                settings.comic,
                list.getOrNull(i + 1)
            )
        } else if (block is ChapterBlock.Picture) {
            val inset = Modifier.padding(
                settings.marginDp.dp,
                Dimens.spaceSm
            ).clip(MomijiTheme.shapes.medium)
            val shown = comicLayout?.let { page ->
                val idx = page.firstItemIndex +
                    FIRST_CHAPTER_BLOCK_INDEX + i
                page.rememberPictureVisibility(idx)
            }
            ChapterPicture(block, if (comic) Modifier else inset, shown)
        } else {
            val source = original?.blocks?.getOrNull(i)
            OriginalBlock(source, settings, style)
            Block(block, settings, style)
        }
    }
}

internal data class ComicChapterLayout(
    val pages: ComicPages,
    val firstItemIndex: Int,
    val zoom: ComicZoom,
    val background: Color,
    val pictures: MutableMap<Int, Unit>
) {
    /**
     * Keep a visibility callback stable between row recompositions.
     *
     * @param listIndex Zero-based index in this strip.
     * @return Callback that updates visibility for this picture's row.
     */
    @Composable
    fun rememberPictureVisibility(listIndex: Int): (Boolean) -> Unit =
        remember(pictures, listIndex) {
            { shown ->
                if (shown) {
                    pictures[listIndex] = Unit
                } else {
                    val _ = pictures.remove(listIndex)
                }
            }
        }
}

@Composable
private fun OriginalBlock(
    source: ChapterBlock?,
    settings: ReaderSettings,
    style: TextStyle
) {
    if (source == null || source == ChapterBlock.Separator) return
    val ink = MomijiTheme.colors.textSoft
    Block(source, settings, style.copy(color = ink))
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
            MomijiDivider(gap, color = MomijiTheme.colors.textSoft)

        is ChapterBlock.Picture -> Unit
    }
}

@Composable
private fun marked(text: AnnotatedString, settings: ReaderSettings) =
    remember(text, settings.boldWordStarts) {
        if (!settings.boldWordStarts) return@remember text
        buildAnnotatedString {
            append(text)
            val bold = SpanStyle(fontWeight = FontWeight.Bold)
            for (part in wordStarts(text.text)) {
                addStyle(bold, part.first, part.last + 1)
            }
        }
    }

/**
 * Build body typography from reader settings and active theme color.
 *
 * @param settings Font, size, spacing, and alignment for body text.
 * @return Style that wraps and hyphenates text as paragraphs.
 */
@Composable
internal fun readingStyle(settings: ReaderSettings) = TextStyle(
    color = MomijiTheme.colors.text,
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
