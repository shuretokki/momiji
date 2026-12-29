package io.github.shuretokki.momiji.chapters

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shuretokki.momiji.R
import io.github.shuretokki.momiji.design.keyedItems
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.shared.Dimens
import kotlinx.coroutines.flow.drop

/**
 * Place searchable chapter rows below a novel's own content.
 *
 * Editing a search moves to its first result position.
 *
 * @param chapters Chapters and reading marks to show.
 * @param heading Title, row positions, and empty-state options.
 * @param onOpen Action for a selected chapter.
 * @param onBack Action when a reader taps Back.
 * @param header Rows to place before chapter controls and links.
 */
@Composable
internal fun NovelChapters(
    chapters: ChapterLinks,
    heading: NovelChapterHeading,
    onOpen: (ChapterLink) -> Unit,
    onBack: () -> Unit,
    header: LazyListScope.() -> Unit
) {
    val state = rememberChapterBrowserState(heading)
    val shown = state.visible(chapters)
    LaunchedEffect(state) {
        snapshotFlow { state.field.text.toString() }.drop(1)
            .collect { state.showChapter(0) }
    }
    Box(Modifier.fillMaxSize()) {
        Column {
            ChapterList(
                state,
                shown,
                Modifier.weight(1f),
                WindowInsets.navigationBars.asPaddingValues()
            ) {
                header()
                if (heading.title != null) {
                    item {
                        ChapterTools(
                            state,
                            shown.links.size,
                            Modifier.appearing(this)
                                .padding(horizontal = Dimens.spaceMd)
                        ) { ChapterCount(heading.title) }
                    }
                }
                chapterRows(
                    shown,
                    onOpen,
                    showEmpty = heading.showEmpty
                )
                if (state.field.text.isNotEmpty()) {
                    item { Spacer(Modifier.fillParentMaxHeight()) }
                }
            }
        }
        ChapterBar(state, heading, shown.links.size, onBack)
    }
}

/**
 * Show a chapter picker that highlights a reader's current chapter.
 *
 * Scroll near this chapter when opening or when selection or
 * available chapters change, if this chapter appears in this list.
 *
 * @param chapters Chapters and reading marks to show.
 * @param onOpen Action for a selected chapter.
 */
@Composable
internal fun ReaderChapters(
    chapters: ChapterLinks,
    onOpen: (ChapterLink) -> Unit
) {
    val state = rememberChapterBrowserState()
    val shown = state.visible(chapters)
    val path = chapters.reading
    LaunchedEffect(path, chapters.links) {
        val here = shown.links.indexOfFirst { it.path == path }
        if (here >= 0) state.scroll.scrollToItem(chapterStart(here))
    }
    Box(Modifier.fillMaxSize()) {
        Column {
            ChapterTools(
                state,
                shown.links.size,
                Modifier.padding(horizontal = Dimens.spaceMd)
            ) { ChapterCount(stringResource(R.string.chapters_title)) }
            ChapterList(state, shown, Modifier.weight(1f)) {
                chapterRows(shown, onOpen, raiseReading = true)
            }
        }
    }
}

@Composable
private fun rememberChapterBrowserState(
    heading: NovelChapterHeading? = null
): ChapterBrowserState {
    val field = rememberTextFieldState()
    val scroll = rememberLazyListState()
    val order = rememberSaveable { mutableStateOf(false) }
    val show = rememberUpdatedState(heading?.title != null)
    return remember(field, scroll, order, heading?.precedingRows) {
        ChapterBrowserState(
            field,
            scroll,
            order,
            show,
            heading?.precedingRows,
            heading?.coverText
        )
    }
}

@Composable
private fun ChapterBrowserState.visible(
    chapters: ChapterLinks
): ChapterLinks {
    val query = field.text.toString()
    val order = newestFirst
    val links = remember(chapters.links, query, order) {
        chapters.links.visibleChapters(query, order)
    }
    return chapters.copy(links = links)
}

@Composable
private fun ChapterList(
    state: ChapterBrowserState,
    shown: ChapterLinks,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(),
    content: LazyListScope.() -> Unit
) = Box(modifier) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state.scroll,
        padding,
        content = content
    )
    ChapterThumb(shown, state)
}

private fun Modifier.appearing(scope: LazyItemScope) = with(scope) {
    animateItem(placementSpec = null, fadeOutSpec = null)
}

private fun LazyListScope.chapterRows(
    shown: ChapterLinks,
    onOpen: (ChapterLink) -> Unit,
    raiseReading: Boolean = false,
    showEmpty: Boolean = true
) {
    keyedItems(shown.links, { it.path.text }) { link ->
        val mark = when (link.path) {
            shown.reading -> ChapterStatus.Reading
            in shown.finished -> ChapterStatus.Read
            else -> ChapterStatus.Unread
        }
        ChapterRow(
            link,
            mark,
            raiseReading && mark == ChapterStatus.Reading,
            onOpen = { onOpen(link) },
            modifier = Modifier.appearing(this)
        )
    }
    if (showEmpty && shown.links.isEmpty()) {
        item { Text(stringResource(R.string.no_chapters)) }
    }
}

private const val LEADING_ROWS = 2

/**
 * Keep earlier rows visible when scrolling to a target chapter.
 *
 * @param row Zero-based index of a target chapter.
 * @return Zero-based starting row, clamped at zero.
 */
internal fun chapterStart(row: Int) = maxOf(0, row - LEADING_ROWS)

/**
 * Find an endpoint by reading order regardless of display order.
 *
 * @param count Number of visible chapters.
 * @param newestFirst Whether display order starts with newer chapters.
 * @param last Whether to choose a final chapter in reading order.
 * @return Index in display order, starting at zero. Zero if empty.
 */
internal fun chapterEdge(
    count: Int,
    newestFirst: Boolean,
    last: Boolean
): Int = if (last.xor(newestFirst)) maxOf(0, count - 1) else 0

@Immutable
internal data class ChapterLinks(
    val links: List<ChapterLink>,
    val finished: Set<ChapterPath>,
    val reading: ChapterPath?
)

internal data class NovelChapterHeading(
    val name: String,
    val author: String,
    val title: String?,
    val precedingRows: Int,
    val showEmpty: Boolean,
    val coverText: IntState,
    val fromHomeCover: Boolean
)

internal class ChapterBrowserState(
    val field: TextFieldState,
    val scroll: LazyListState,
    newest: MutableState<Boolean>,
    hasHeading: State<Boolean>,
    private val headingRow: Int?,
    private val coverText: IntState?
) {
    var newestFirst by newest
        private set
    var focused by mutableStateOf(false)
    var searching by mutableStateOf(false)
        private set
    val pinned by derivedStateOf {
        headingRow != null && hasHeading.value &&
            isBehindBar(headingRow)
    }
    val behindBar by derivedStateOf {
        coverText != null && textTop(coverText.intValue) < barHeightPx
    }
    val firstRow = headingRow?.plus(1) ?: 0
    var barHeightPx by mutableIntStateOf(0)

    private fun isBehindBar(row: Int): Boolean {
        val rows = scroll.layoutInfo.visibleItemsInfo
        val item = rows.find { it.index == row }
            ?: return scroll.firstVisibleItemIndex > row
        return item.offset + item.size <= barHeightPx
    }

    private fun textTop(textHeightPx: Int): Int {
        val banner = scroll.layoutInfo.visibleItemsInfo.firstOrNull()
        return when (banner?.index) {
            null -> Int.MAX_VALUE
            0 -> banner.offset + banner.size - textHeightPx
            else -> 0
        }
    }

    /** Show a search field and request keyboard focus. */
    fun openSearch() {
        focused = true
        searching = true
    }

    /** Hide a search field, release focus, and clear its query. */
    fun closeSearch() {
        focused = false
        searching = false
        field.clearText()
    }

    /**
     * Keep scroll position when reordering with an unpinned heading.
     *
     * If there is no heading row or its controls are pinned, jump to
     * chapter row zero.
     *
     * @param newest Whether to put newer chapters first.
     */
    fun sort(newest: Boolean) {
        val stay = headingRow != null && !pinned
        newestFirst = newest
        if (stay) {
            scroll.requestScrollToItem(
                scroll.firstVisibleItemIndex,
                scroll.firstVisibleItemScrollOffset
            )
        } else {
            showChapter(0)
        }
    }

    /**
     * Request a scroll to an endpoint in reading order.
     *
     * @param count Number of visible chapters.
     * @param last Whether to jump to a final chapter in reading order.
     */
    fun jumpToEdge(count: Int, last: Boolean) {
        showChapter(chapterEdge(count, newestFirst, last))
    }

    /**
     * Request a scroll that places a chapter below any top bar.
     *
     * @param row Zero-based chapter row, excluding header rows.
     */
    fun showChapter(row: Int) =
        scroll.requestScrollToItem(firstRow + row, -barHeightPx)
}
