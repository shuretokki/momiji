package io.github.shuretokki.sonnet.library

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import io.github.shuretokki.sonnet.navigation.NovelPage
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.storage.JsonSerializer
import io.github.shuretokki.sonnet.storage.recoveringDataStore
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex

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
        finished: Set<String>
    ) = edit(seed) { it.read(at, clock.millis(), today(), finished) }

    suspend fun look(seed: NovelRecord, chapters: List<ChapterLink>) =
        edit(seed) {
            val novel = it.withLegacyFinished(chapters)
            if (novel.kept) novel.looked(chapters.size) else novel
        }

    suspend fun checkEvery(rate: CheckRate) {
        val _ = store.updateData { it.copy(checks = rate) }
    }

    suspend fun updateShelf(change: (NovelShelf) -> NovelShelf) {
        val _ = store.updateData { change(it) }
    }

    /**
     * Ask each saved novel for new chapters, as often as a person chose.
     *
     * @param count Chapters that a source lists now, or null when a
     *   source cannot tell.
     */
    suspend fun check(count: suspend (NovelKey) -> Int?) {
        if (!checkLock.tryLock()) return
        try {
            val now = clock.millis()
            val old = shelf.first()
            val wait = old.checks.intervalMs
            if (wait == null ||
                now - old.checkedAtMs in 0..<wait
            ) {
                return
            }
            val byKey = old.saved.mapNotNull { novel ->
                currentCoroutineContext().ensureActive()
                count(novel.key)?.let { novel.key to it }
            }.toMap()
            currentCoroutineContext().ensureActive()
            updateShelf { it.counted(byKey, now) }
        } finally {
            checkLock.unlock()
        }
    }
}

private fun NovelShelf.counted(byKey: Map<NovelKey, Int>, now: Long) =
    copy(
        checkedAtMs = now,
        novels = novels.map { novel ->
            val total = byKey[novel.key]?.takeIf { novel.saved }
            total?.let(novel::counted) ?: novel
        }
    )

/** Describe this novel for a shelf that may not know it yet. */
internal fun NovelPage.record(sourceName: String) =
    NovelRecord(NovelKey(source, path), name, sourceName, cover)

internal fun NovelRecord.page() =
    NovelPage(key.source, key.path, name, cover)
