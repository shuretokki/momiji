package io.github.shuretokki.sonnet.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.shuretokki.sonnet.SonnetApplication
import io.github.shuretokki.sonnet.design.LoadState
import io.github.shuretokki.sonnet.design.loadState
import io.github.shuretokki.sonnet.design.screenScope
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.library.record
import io.github.shuretokki.sonnet.navigation.ReadPage
import io.github.shuretokki.sonnet.novel.FIRST_CHAPTER_PAGE
import io.github.shuretokki.sonnet.novel.cleanNovel
import io.github.shuretokki.sonnet.novel.novelText
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.SourceGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal interface ReaderActions {
    fun open(path: String)

    fun showListPage(page: Int)

    fun move(step: Int)

    fun loadAhead()

    fun retry()

    fun answerHosts(allowed: Boolean)

    fun edit(change: (ReaderSettings) -> ReaderSettings)

    fun keepPlace(spot: Spot, offsetPx: Int)

    /** Load one more chapter below those on screen. */
    fun extend()
}

/** Where reading settings and places are kept. */
internal interface ReaderStore {
    suspend fun read(): ReaderSettings

    suspend fun edit(change: (ReaderSettings) -> ReaderSettings)

    suspend fun keep(place: ReadingPlace)
}

internal class ReaderViewModel(
    initial: ReaderState,
    private val fetchBlocks: suspend (String) -> List<ChapterBlock>,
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

    init {
        val _ = viewModelScope.launch {
            val settings = store.read()
            mutableState.update { it.copy(settings = settings) }
        }
        open(initial.path, initial.openPage)
        loadList(initial.list.page)
    }

    override fun open(path: String) = open(path, state.value.list)

    override fun showListPage(page: Int) {
        val s = state.value
        if (page in 1..s.list.totalPages && page != s.list.page) {
            loadList(page)
        }
    }

    private fun open(path: String, page: ChapterList) {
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
                blocks = LoadState.Loading
            )
        }
        reading = viewModelScope.launch {
            val early = ready?.blocks?.await() as? LoadState.Ready
            val blocks = early ?: loadState { fetchBlocks(path) }
            mutableState.update { it.copy(blocks = blocks) }
        }
    }

    override fun move(step: Int) {
        val s = state.value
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
        val path = state.value.neighbour(1)?.path ?: return
        if (ahead?.path == path) return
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
        mutableState.update {
            it.copy(settings = it.settings?.let(change)?.clamped())
        }
        val _ = viewModelScope.launch { store.edit(change) }
    }

    override fun extend() {
        if (extending?.isActive == true) return
        val next = state.value.following() ?: return
        extending = viewModelScope.launch {
            val load = loadState { fetchBlocks(next.path) }
            if (load is LoadState.Ready) {
                val more =
                    ReadyChapter(next.path, next.name, load.value)
                mutableState.update { it.copy(later = it.later + more) }
            }
        }
    }

    override fun keepPlace(spot: Spot, offsetPx: Int) {
        mutableState.update { it.copy(path = spot.chapter.path) }
        val s = state.value
        val place = ReadingPlace(
            s.path,
            s.title,
            s.openPage.page,
            spot.item,
            offsetPx
        )
        val _ = viewModelScope.launch { store.keep(place) }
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
    val path: String,
    val blocks: Deferred<LoadState<List<ChapterBlock>>>
)

internal fun readerViewModel(
    route: ReadPage,
    plugin: InstalledPlugin?,
    app: SonnetApplication,
    compute: CoroutineDispatcher = Dispatchers.Default
): ReaderViewModel {
    val novel = route.novel
    val source = novel.source
    val gateway = app.gateway(source)
    val sourceName = (plugin?.name ?: source.id).novelText()
    return ReaderViewModel(
        ReaderState(
            sourceName,
            route.place.path,
            ChapterList(route.place.listPage),
            start = route.place,
            novelName = novel.name
        ),
        fetchBlocks = { path ->
            val fetch = suspend {
                val content = gateway.use { it.chapter(path) }
                withContext(compute) {
                    content.blocks(source, path, plugin?.site)
                }
            }
            app.pluginHealth.observeLoad(
                source,
                HealthStep.Chapter,
                fetch
            ) { body ->
                HealthOutcome.Working.takeIf { body.isNotEmpty() }
            }
        },
        fetchList = {
            gateway.chapterList(novel.path, it, compute)
        },
        saveHost = gateway::saveHost,
        store = object : ReaderStore {
            override suspend fun read() = app.readerSettings.first()

            override suspend fun edit(
                change: (ReaderSettings) -> ReaderSettings
            ) = app.updateReaderSettings(change)

            override suspend fun keep(place: ReadingPlace) =
                app.novels.read(novel.record(sourceName), place)
        }
    )
}

private suspend fun SourceGateway.chapterList(
    novelPath: String,
    page: Int,
    compute: CoroutineDispatcher
): ChapterList {
    val novel = use { it.novel(novelPath) }
    val total = novel.totalPages?.coerceAtLeast(1) ?: 1
    val links = if (page == FIRST_CHAPTER_PAGE) {
        novel.chapters
    } else {
        use { it.chapters(novelPath, page.toString()) }
    }
    return withContext(compute) {
        val clean = novel.copy(chapters = links).cleanNovel()
        ChapterList(page, total, clean.chapters)
    }
}
