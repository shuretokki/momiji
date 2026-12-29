package io.github.shuretokki.momiji.reader

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.HostApprovalNeeded
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.reader.comic.ComicSize
import io.github.shuretokki.momiji.source.LoadState
import io.github.shuretokki.momiji.source.loadState
import io.github.shuretokki.momiji.source.screenScope
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ReaderViewModel(
    initial: ReaderState,
    private val fetchBlocks:
    suspend (ChapterPath) -> List<ChapterBlock>,
    private val fetchList: suspend (page: Int) -> ChapterList,
    private val saveHost: suspend (String, Boolean) -> Unit,
    private val store: ReaderStore,
    scope: CoroutineScope = screenScope()
) : ViewModel(scope),
    ReaderActions {
    private val mutableState = MutableStateFlow(initial)
    val state = mutableState.asStateFlow()
    private var reading: Job? = null
    private var listing: Job? = null
    private var extending: Job? = null
    private var ahead: Ahead? = null
    override val duration = ReadingDuration(
        SystemClock::elapsedRealtime
    ) { span ->
        val _ = viewModelScope.launch(
            start = CoroutineStart.UNDISPATCHED
        ) {
            withContext(NonCancellable) {
                try {
                    store.addDuration(span)
                } catch (_: IOException) {
                    return@withContext
                }
            }
        }
    }

    init {
        val _ = viewModelScope.launch {
            store.settings.collect { new ->
                mutableState.update { it.copy(settings = new) }
            }
        }
        if (!initial.resumeFromShelf) {
            open(initial.path, initial.openPage)
        }
        val _ = viewModelScope.launch {
            val old = store.progress()
            val at = old.place.takeIf { initial.resumeFromShelf }
            val page = at?.let { ChapterList(it.listPage) }
            mutableState.update {
                it.copy(
                    list = page ?: it.list,
                    from = it.from ?: old.place,
                    finished = old.finished + it.finished
                )
            }
            if (initial.resumeFromShelf) {
                open(at?.path ?: initial.path, page ?: initial.openPage)
            }
            loadList(page?.page ?: initial.list.page)
        }
    }

    override fun open(path: ChapterPath) {
        val s = state.value
        val page = s.resume?.takeIf { it.path == path }?.listPage
        if (page == null || page == s.list.page) {
            open(path, s.list)
        } else {
            open(path, ChapterList(page))
            loadList(page)
        }
    }

    private fun open(path: ChapterPath, page: ChapterList) {
        reading?.cancel()
        extending?.cancel()
        val ready = ahead?.takeIf { it.path == path }
        if (ready == null) ahead?.blocks?.cancel()
        ahead = null
        mutableState.update {
            it.copy(
                path = path,
                opened = path,
                later = emptyList(),
                openPage = page,
                blocks = LoadState.Loading,
                start = it.from?.takeIf { at -> at.path == path }
                    ?: it.start
            )
        }
        reading = viewModelScope.launch {
            val early = ready?.blocks?.await() as? LoadState.Ready
            val blocks = early ?: loadState { fetchBlocks(path) }
            mutableState.update { it.copy(blocks = blocks) }
        }
    }

    override fun showListPage(page: Int) {
        val s = state.value
        if (page in 1..s.list.totalPages && page != s.list.page) {
            loadList(page)
        }
    }

    override fun move(step: Int) {
        val s = state.value
        if (s.leavesRead) {
            // a chapter beside this one follows it, even if skipped fast.
            val here = s.placeAt(0, 0, finished = true)
            mutableState.update { it.copy(from = here) }
        }
        val link = s.neighbour(step)
        if (link != null) {
            open(link.path, s.openPage)
        } else if (s.canMove(step)) {
            loadList(s.openPage.page + step) {
                val links = it.chapters
                val edge = if (step > 0) links.first() else links.last()
                if (state.value.path == s.path) open(edge.path, it)
            }
        }
    }

    override fun loadAhead() {
        val s = state.value
        if (!s.allowsChapterPrefetch) return
        val path = s.neighbour(1)?.path
            ?.takeUnless { ahead?.path == it } ?: return
        ahead = Ahead(
            path,
            viewModelScope.async {
                loadState { fetchBlocks(path) }
            }
        )
    }

    override fun retry() {
        val s = state.value
        if (s.blocks is LoadState.Failed) open(s.path, s.openPage)
        if (s.listLoad is LoadState.Failed) loadList(s.list.page)
    }

    override fun answerHosts(allowed: Boolean) {
        val s = state.value
        val request =
            listOf(s.blocks, s.listLoad).firstNotNullOfOrNull {
                (it as? LoadState.Failed)?.error as? HostApprovalNeeded
            } ?: return
        val _ = viewModelScope.launch {
            for (host in request.hosts) saveHost(host, allowed)
            retry()
        }
    }

    override fun edit(change: (ReaderSettings) -> ReaderSettings) {
        val _ = viewModelScope.launch { store.edit(change) }
    }

    override fun extend() {
        val s = state.value
        if (!s.allowsChapterPrefetch || extending?.isActive == true) {
            return
        }
        val next = s.following() ?: return
        extending = viewModelScope.launch {
            val load = loadState { fetchBlocks(next.path) }
            if (load is LoadState.Ready) {
                val more =
                    ReadyChapter(next.path, next.name, load.value)
                mutableState.update { it.copy(later = it.later + more) }
            }
        }
    }

    override fun keepPlace(
        spot: Spot,
        offsetPx: Int,
        finished: Boolean,
        sizes: Map<SourcePicture, ComicSize>
    ) {
        val old = state.value
        val path = spot.chapter.path
        // a closing page can still report a chapter that was left.
        if (!old.hasContent(path)) return
        val read = finished && spot.chapter.hasAllComicSizes(sizes)
        val done = read || path != old.path
        val s = old.copy(path = path)
        val at = s.placeAt(spot.item, offsetPx, done)
        store.keepVisiblePosition(at)
        val place = s.resume?.takeUnless { done } ?: at
        val paths = old.chaptersToFinishAbove(path, sizes) +
            listOfNotNull(path.takeIf { read })
        mutableState.update {
            it.copy(
                path = path,
                from = place,
                finished = it.finished + paths
            )
        }
        val kind = when {
            place.path != path -> null
            spot.chapter.isComic -> TitleKind.Comic
            else -> TitleKind.Novel
        }
        // start this write inline. Navigation can cancel this scope on exit.
        val _ = viewModelScope.launch(
            start = CoroutineStart.UNDISPATCHED
        ) {
            withContext(NonCancellable) {
                store.keep(place, paths, kind)
            }
        }
    }

    private fun loadList(page: Int, then: (ChapterList) -> Unit = {}) {
        listing?.cancel()
        mutableState.update {
            it.copy(
                list = it.list.copy(page = page),
                listLoad = LoadState.Loading
            )
        }
        listing = viewModelScope.launch {
            val load = loadState { fetchList(page) }
            val list = (load as? LoadState.Ready)?.value
            mutableState.update { s ->
                val open = list?.takeIf { page == s.openPage.page }
                s.copy(
                    list = list ?: s.list,
                    listLoad = load,
                    openPage = open ?: s.openPage
                )
            }
            if (list != null && list.chapters.isNotEmpty()) then(list)
        }
    }
}

private class Ahead(
    val path: ChapterPath,
    val blocks: Deferred<LoadState<List<ChapterBlock>>>
)

internal interface ReaderActions {
    val duration: ReadingDuration

    /**
     * Open a chapter as a fresh strip, restoring its saved place
     * when available.
     *
     * @param path Chapter to open.
     */
    fun open(path: ChapterPath)

    /**
     * Load another page for chapter choices without opening a chapter.
     *
     * @param page One-based page number. This action skips selected
     *     or out-of-range pages.
     */
    fun showListPage(page: Int)

    /**
     * Open an adjacent chapter, crossing a chapter-list page if needed.
     *
     * @param step Direction, -1 for previous or 1 for next.
     */
    fun move(step: Int)

    /** Fetch a next chapter on this list page for a later open. */
    fun loadAhead()

    /** Retry failed chapter content or chapter-list loads. */
    fun retry()

    /**
     * Save a pending host decision and retry failed loads.
     *
     * Has no effect when no approval request is pending.
     *
     * @param allowed True to allow each requested host, false to deny.
     */
    fun answerHosts(allowed: Boolean)

    /**
     * Save a reader settings change without reopening a chapter.
     *
     * @param change Transformation from stored to desired settings.
     */
    fun edit(change: (ReaderSettings) -> ReaderSettings)

    /**
     * Save a reading place unless a distant saved place takes priority.
     *
     * Ignore positions from chapters without loaded content.
     *
     * @param spot Identifies a first visible item.
     * @param offsetPx Measures pixels into a first visible item.
     * @param finished Whether this chapter's end is visible.
     * @param sizes Maps each measured picture to its dimensions.
     */
    fun keepPlace(
        spot: Spot,
        offsetPx: Int,
        finished: Boolean,
        sizes: Map<SourcePicture, ComicSize> = emptyMap()
    )

    /**
     * Load one more chapter below those on screen.
     *
     * Skip when prefetch is disabled, an extension is in progress, or
     * this list page has no next chapter to append.
     */
    fun extend()
}

/** Persist reading settings and progress across reader sessions. */
internal interface ReaderStore {
    val settings: Flow<ReaderSettings>

    /**
     * Add an elapsed interval to local history for this title.
     *
     * If this reader's history was cleared, discard that interval.
     *
     * @param elapsedMs Interval length in milliseconds.
     * @throws java.io.IOException If a history read or write fails.
     */
    suspend fun addDuration(elapsedMs: Long)

    /**
     * Apply a change to saved reading preferences.
     *
     * @param change Transformation from saved to desired settings.
     */
    suspend fun edit(change: (ReaderSettings) -> ReaderSettings)

    /**
     * Read saved progress for this title.
     *
     * @return Saved place and finished chapters, with a null place and
     *     empty set when no progress has been kept.
     */
    suspend fun progress(): ReaderProgress

    /**
     * Save a visible chapter and position for Android task restoration.
     *
     * Stores without task state skip this write.
     *
     * @param place Visible position, including a sampled chapter.
     */
    fun keepVisiblePosition(place: ReadingPlace) = Unit

    /**
     * Keep a resume position and newly finished chapters for a title.
     *
     * @param place Position to offer on a later visit.
     * @param finished Chapters newly confirmed as read, possibly empty.
     * @param learned Observed title kind, or null to keep its prior
     *     value.
     */
    suspend fun keep(
        place: ReadingPlace,
        finished: Set<ChapterPath>,
        learned: TitleKind?
    )
}
