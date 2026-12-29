package io.github.shuretokki.momiji.navigation

import io.github.shuretokki.momiji.content.FIRST_CHAPTER_PAGE
import io.github.shuretokki.momiji.content.cleanNovel
import io.github.shuretokki.momiji.content.novelText
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.library.record
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.HealthOutcome
import io.github.shuretokki.momiji.plugin.HealthStep
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceGateway
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.reader.ChapterList
import io.github.shuretokki.momiji.reader.ReaderProgress
import io.github.shuretokki.momiji.reader.ReaderSettings
import io.github.shuretokki.momiji.reader.ReaderState
import io.github.shuretokki.momiji.reader.ReaderStore
import io.github.shuretokki.momiji.reader.ReaderViewModel
import io.github.shuretokki.momiji.reader.blocks
import io.github.shuretokki.momiji.reader.readerSettings
import io.github.shuretokki.momiji.reader.updateReaderSettings
import io.github.shuretokki.momiji.runtime.MomijiApplication
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Connect a chapter reader to its source, settings, and saved progress.
 *
 * @param route Novel and reading place to open.
 * @param plugin Installed source metadata, or null when unavailable.
 * @param app Application that supplies storage and source access.
 * @param onVisiblePosition Receives checkpoints during reading and sampling.
 * @param compute Dispatcher for preparing chapter content and lists.
 * @return Model that loads chapter content and keeps reading progress.
 */
internal fun readerViewModel(
    route: ReadPage,
    plugin: InstalledPlugin?,
    app: MomijiApplication,
    onVisiblePosition: (ReadingPlace) -> Unit,
    compute: CoroutineDispatcher = Dispatchers.Default
): ReaderViewModel {
    val novel = route.novel
    val source = novel.source
    val gateway = app.gateway(source)
    val state = readerState(route, plugin)
    return ReaderViewModel(
        state,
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
        store = NovelReaderStore(
            app,
            novel.record(state.sourceName),
            onVisiblePosition
        )
    )
}

/**
 * Seed a reader from its route before any chapters load.
 *
 * @param route Novel and reading place to open.
 * @param plugin Source metadata, or null to use its ID as a label and
 *     allow chapter prefetch.
 * @return Initial reader state with a chapter path and empty list page.
 */
internal fun readerState(route: ReadPage, plugin: InstalledPlugin?) =
    ReaderState(
        (plugin?.name ?: route.novel.source.id).novelText(),
        route.place.path,
        ChapterList(route.place.listPage),
        start = route.place,
        novelName = route.novel.name,
        allowsChapterPrefetch = plugin?.allowsChapterPrefetch ?: true,
        resumeFromShelf = route.resumeFromShelf
    )

private suspend fun SourceGateway.chapterList(
    novelPath: NovelPath,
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

private class NovelReaderStore(
    private val app: MomijiApplication,
    seed: NovelRecord,
    private val onVisiblePosition: (ReadingPlace) -> Unit
) : ReaderStore {
    override val settings = app.readerSettings
    private val reading = app.novels.openReading(seed)

    override suspend fun addDuration(elapsedMs: Long) =
        reading.addDuration(elapsedMs)

    override suspend fun edit(
        change: (ReaderSettings) -> ReaderSettings
    ) = app.updateReaderSettings(change)

    override suspend fun progress(): ReaderProgress {
        val old = reading.progress()
        return ReaderProgress(old?.place, old?.finished.orEmpty())
    }

    override fun keepVisiblePosition(place: ReadingPlace) =
        onVisiblePosition(place)

    override suspend fun keep(
        place: ReadingPlace,
        finished: Set<ChapterPath>,
        learned: TitleKind?
    ) = reading.keep(place, finished, learned)
}
