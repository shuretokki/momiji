package io.github.shuretokki.momiji.reader

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelLibrary
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.NovelShelfSerializer
import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.source.LoadState
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ReadingRestoreTest {
    @get:Rule
    val dir = TemporaryFolder()
    private val novel = NovelRecord(
        NovelKey(
            SourceKey("https://list.example", "a"),
            NovelPath("/novel")
        ),
        "Novel",
        "Source"
    )
    private val links = listOf(
        ChapterLink("One", ChapterPath("/1")),
        ChapterLink("Two", ChapterPath("/2"))
    )

    @Test(timeout = 5000)
    fun closedReader_finishesPendingSaveAndReopensLaterChapter() =
        runBlocking {
            val file = File(dir.root, "novels.json")
            val later = ChapterPath("/2")
            withLibrary(file) { library ->
                val job = Job(coroutineContext.job)
                val scope = CoroutineScope(coroutineContext + job)
                val started = CompletableDeferred<Unit>()
                val release = CompletableDeferred<Unit>()
                val session = library.openReading(novel)
                session.keep(
                    ReadingPlace(ChapterPath("/1"), "One", 1, 1, 0),
                    emptySet(),
                    TitleKind.Novel
                )
                val vm = scope.reader(
                    session,
                    path = later,
                    beforeKeep = {
                        started.complete(Unit)
                        release.await()
                    }
                )
                val strip = checkNotNull(vm.ready().strip)
                vm.keepPlace(strip.spot(60), 20, finished = false)
                try {
                    started.await()
                    job.cancel()
                } finally {
                    release.complete(Unit)
                    job.cancelAndJoin()
                }
            }

            val reopened = withLibrary(file) { library ->
                val job = Job(coroutineContext.job)
                val scope = CoroutineScope(coroutineContext + job)
                val session = library.openReading(novel)
                val vm = scope.reader(session, resumeFromShelf = true)
                vm.ready().also { job.cancelAndJoin() }
            }

            assertEquals(later, reopened.opened)
            assertEquals(
                ReadingPlace(later, "Two", 1, 60, 20),
                reopened.start
            )
        }

    private suspend fun <T> withLibrary(
        file: File,
        body: suspend CoroutineScope.(NovelLibrary) -> T
    ): T {
        val io = CoroutineScope(Dispatchers.IO + Job())
        val storage = OkioStorage(FileSystem.SYSTEM, ShelfCodec) {
            file.toOkioPath()
        }
        val store = DataStoreFactory.create(storage, scope = io)
        return try {
            coroutineScope {
                body(NovelLibrary(store))
            }
        } finally {
            // datastore allows one open store per file.
            io.coroutineContext.job.cancelAndJoin()
        }
    }

    private fun CoroutineScope.reader(
        session: NovelLibrary.ReadingSession,
        path: ChapterPath = ChapterPath("/1"),
        resumeFromShelf: Boolean = false,
        beforeKeep: suspend () -> Unit = {}
    ) = ReaderViewModel(
        ReaderState(
            "Source",
            path,
            ChapterList(1),
            resumeFromShelf = resumeFromShelf
        ),
        fetchBlocks = { List(100) { ChapterBlock.Separator } },
        fetchList = { ChapterList(it, 1, links) },
        saveHost = { _, _ -> },
        SessionStore(session, beforeKeep),
        scope = this
    )

    private suspend fun ReaderViewModel.ready() = state.first {
        it.blocks is LoadState.Ready && it.listLoad is LoadState.Ready
    }
}

private class SessionStore(
    private val session: NovelLibrary.ReadingSession,
    private val beforeKeep: suspend () -> Unit
) : ReaderStore {
    override val settings = flowOf(ReaderSettings())

    override suspend fun addDuration(elapsedMs: Long) =
        session.addDuration(elapsedMs)

    override suspend fun edit(
        change: (ReaderSettings) -> ReaderSettings
    ) = Unit

    override suspend fun progress(): ReaderProgress {
        val old = session.progress()
        return ReaderProgress(old?.place, old?.finished.orEmpty())
    }

    override suspend fun keep(
        place: ReadingPlace,
        finished: Set<ChapterPath>,
        learned: TitleKind?
    ) {
        beforeKeep()
        session.keep(place, finished, learned)
    }
}

private object ShelfCodec : OkioSerializer<NovelShelf> {
    override val defaultValue = NovelShelfSerializer.defaultValue

    override suspend fun readFrom(source: BufferedSource) =
        NovelShelfSerializer.readFrom(source.inputStream())

    override suspend fun writeTo(t: NovelShelf, sink: BufferedSink) =
        NovelShelfSerializer.writeTo(t, sink.outputStream())
}
