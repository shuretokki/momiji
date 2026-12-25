package io.github.shuretokki.sonnet.chapters

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import io.github.shuretokki.sonnet.novel.visibleChapters
import io.github.shuretokki.sonnet.plugin.ChapterLink
import kotlinx.coroutines.flow.drop

private const val LEADING_ROWS = 2

internal data class ChapterLinks(val links: List<ChapterLink>)

internal data class NovelChapterHeading(
    val title: String?,
    val precedingRows: Int,
    val showEmpty: Boolean
)

internal class ChapterBrowserState(
    val field: TextFieldState,
    val scroll: LazyListState,
    newest: MutableState<Boolean>,
    hasHeading: State<Boolean>,
    private val headingRow: Int?
) {
    var newestFirst by newest
        private set
    var focused by mutableStateOf(false)
    val pinned by derivedStateOf {
        headingRow != null && hasHeading.value &&
            scroll.firstVisibleItemIndex >= headingRow
    }
    val firstRow = headingRow?.plus(1) ?: 0
    var barHeightPx by mutableIntStateOf(0)

    fun toggleSort() {
        val stay = headingRow != null && !pinned
        newestFirst = !newestFirst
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
            heading?.precedingRows
        )
    }
}

@Composable
private fun ChapterBrowserState.visible(
    chapters: ChapterLinks
): ChapterLinks {
    val query = field.text.toString()
    val order = newestFirst
    return remember(chapters, query, order) {
        ChapterLinks(chapters.links.visibleChapters(query, order))
    }
}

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
                            heading.title,
                            state,
                            shown,
                            Modifier.appearing(this)
                        )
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
        ChapterBar(state, onBack)
    }
}

@Composable
internal fun ReaderChapters(
    chapters: ChapterLinks,
    activePath: String,
    onOpen: (ChapterLink) -> Unit
) {
    val state = rememberChapterBrowserState()
    val shown = state.visible(chapters)
    LaunchedEffect(activePath, chapters) {
        val here = shown.links.indexOfFirst { it.path == activePath }
        if (here >= 0) state.scroll.scrollToItem(chapterStart(here))
    }
    Box(Modifier.fillMaxSize()) {
        Column {
            ChapterTools(null, state, shown)
            ChapterList(state, shown, Modifier.weight(1f)) {
                chapterRows(shown, onOpen, activePath)
            }
        }
    }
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

private fun LazyListScope.chapterRows(
    shown: ChapterLinks,
    onOpen: (ChapterLink) -> Unit,
    activePath: String? = null,
    showEmpty: Boolean = true
) {
    items(shown.links, { it.path }) { link ->
        ChapterRow(
            link,
            link.path == activePath,
            Modifier.appearing(this)
        ) { onOpen(link) }
    }
    if (showEmpty && shown.links.isEmpty()) {
        item { Text(stringResource(R.string.no_chapters)) }
    }
}

private fun Modifier.appearing(scope: LazyItemScope) = with(scope) {
    animateItem(placementSpec = null, fadeOutSpec = null)
}

internal fun chapterStart(row: Int) = maxOf(0, row - LEADING_ROWS)

internal fun chapterEdge(
    count: Int,
    newestFirst: Boolean,
    last: Boolean
): Int = if (last.xor(newestFirst)) count - 1 else 0
