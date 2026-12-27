package io.github.shuretokki.sonnet.chapters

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
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.design.keyedItems
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.shared.Dimens
import kotlinx.coroutines.flow.drop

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

internal fun chapterStart(row: Int) = maxOf(0, row - LEADING_ROWS)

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
    val coverText: IntState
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

    fun openSearch() {
        focused = true
        searching = true
    }

    fun closeSearch() {
        focused = false
        searching = false
        field.clearText()
    }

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

    fun jumpToEdge(count: Int, last: Boolean) {
        showChapter(chapterEdge(count, newestFirst, last))
    }

    fun showChapter(row: Int) =
        scroll.requestScrollToItem(firstRow + row, -barHeightPx)
}
