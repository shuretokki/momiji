package io.github.shuretokki.sonnet.library

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.plugin.TitleKind
import io.github.shuretokki.sonnet.routes.NovelPage
import io.github.shuretokki.sonnet.storage.JsonSerializer
import io.github.shuretokki.sonnet.storage.recoveringDataStore
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

internal const val SHELF_FILE = "novels.json"

internal val Context.novelStore by recoveringDataStore(
    SHELF_FILE,
    NovelShelfSerializer
)

internal object NovelShelfSerializer : Serializer<NovelShelf> by
JsonSerializer(NovelShelf(), NovelShelf.serializer(), "novels")

/** Saved novels and reading places on this phone. */
internal class NovelLibrary(
    private val store: DataStore<NovelShelf>,
    private val clock: Clock = Clock.systemDefaultZone()
) {
    val shelf = store.data
    private val checkLock = Mutex()

    fun today(): Long = LocalDate.now(clock).toEpochDay()

    suspend fun edit(
        seed: NovelRecord,
        change: (NovelRecord) -> NovelRecord
    ) = updateShelf { it.edit(seed, change) }

    suspend fun read(
        seed: NovelRecord,
        at: ReadingPlace,
        finished: Set<ChapterPath>,
        learned: TitleKind?
    ) = edit(seed) {
        it.read(at, clock.millis(), today(), finished, learned)
    }

    suspend fun look(seed: NovelRecord, page: SourceNovel) =
        edit(seed) {
            if (!it.kept) return@edit it
            val info = page.details()
            val novel = it.withDetails(info)
            info.chapterCount?.let { count ->
                novel.withLegacyFinished(page.chapters).looked(count)
            } ?: novel
        }

    suspend fun checkEvery(rate: CheckRate) {
        val _ = store.updateData { it.copy(checks = rate) }
    }

    suspend fun updateShelf(change: (NovelShelf) -> NovelShelf) {
        val _ = store.updateData { change(it) }
    }

    /**
     * Save each answer before checking another novel.
     *
     * @param fetchDetails Load novel details. Return null on failure.
     */
    suspend fun check(
        fetchDetails: suspend (NovelKey) -> NovelDetails?
    ) {
        if (!checkLock.tryLock()) return
        try {
            for (novel in shelf.first().due(clock.millis())) {
                currentCoroutineContext().ensureActive()
                val info = fetchDetails(novel.key)
                val now = clock.millis()
                withContext(NonCancellable) {
                    updateShelf { it.recordCheck(novel.key, info, now) }
                }
            }
        } finally {
            checkLock.unlock()
        }
    }
}

private fun NovelShelf.recordCheck(
    key: NovelKey,
    info: NovelDetails?,
    now: Long
) = copy(
    novels = novels.map { novel ->
        if (novel.key != key || !novel.saved) return@map novel
        val entry = novel.copy(checkedAtMs = now)
        if (info == null) return@map entry
        val next = info.chapterCount?.let(entry::counted) ?: entry
        next.withDetails(info)
    }
)

private fun NovelRecord.withDetails(info: NovelDetails) = copy(
    genres = info.genres,
    completed = info.completed,
    saidKind = info.kind ?: saidKind
)

/** Describe this novel for a shelf that may not know it yet. */
internal fun NovelPage.record(sourceName: String) =
    NovelRecord(NovelKey(source, path), name, sourceName, cover)

internal fun NovelRecord.page() =
    NovelPage(key.source, key.path, name, cover)
