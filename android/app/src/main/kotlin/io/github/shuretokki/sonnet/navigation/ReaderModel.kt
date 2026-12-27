package io.github.shuretokki.sonnet.navigation

import io.github.shuretokki.sonnet.content.FIRST_CHAPTER_PAGE
import io.github.shuretokki.sonnet.content.cleanNovel
import io.github.shuretokki.sonnet.content.novelText
import io.github.shuretokki.sonnet.library.NovelRecord
import io.github.shuretokki.sonnet.library.ReadingPlace
import io.github.shuretokki.sonnet.library.record
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SourceGateway
import io.github.shuretokki.sonnet.plugin.TitleKind
import io.github.shuretokki.sonnet.reader.ChapterList
import io.github.shuretokki.sonnet.reader.ReaderProgress
import io.github.shuretokki.sonnet.reader.ReaderSettings
import io.github.shuretokki.sonnet.reader.ReaderState
import io.github.shuretokki.sonnet.reader.ReaderStore
import io.github.shuretokki.sonnet.reader.ReaderViewModel
import io.github.shuretokki.sonnet.reader.blocks
import io.github.shuretokki.sonnet.reader.readerSettings
import io.github.shuretokki.sonnet.reader.updateReaderSettings
import io.github.shuretokki.sonnet.runtime.SonnetApplication
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

internal fun readerViewModel(
    route: ReadPage,
    plugin: InstalledPlugin?,
    app: SonnetApplication,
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
        store = NovelReaderStore(app, novel.record(state.sourceName))
    )
}

internal fun readerState(route: ReadPage, plugin: InstalledPlugin?) =
    ReaderState(
        (plugin?.name ?: route.novel.source.id).novelText(),
        route.place.path,
        ChapterList(route.place.listPage),
        start = route.place,
        novelName = route.novel.name,
        allowsChapterPrefetch = plugin?.allowsChapterPrefetch ?: true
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
    private val app: SonnetApplication,
    private val seed: NovelRecord
) : ReaderStore {
    override val settings = app.readerSettings

    override suspend fun edit(
        change: (ReaderSettings) -> ReaderSettings
    ) = app.updateReaderSettings(change)

    override suspend fun progress(): ReaderProgress {
        val old = app.novels.shelf.first().find(seed.key)
        return ReaderProgress(old?.place, old?.finished.orEmpty())
    }

    override suspend fun keep(
        place: ReadingPlace,
        finished: Set<ChapterPath>,
        learned: TitleKind?
    ) = app.novels.read(seed, place, finished, learned)
}
