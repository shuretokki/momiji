package io.github.shuretokki.sonnet.library

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.sonnet.navigation.NovelPage
import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.storage.JsonSerializer
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first

internal val Context.novelStore: DataStore<NovelShelf> by dataStore(
    fileName = "novels.json",
    serializer = NovelShelfSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { NovelShelf() }
)

internal object NovelShelfSerializer : Serializer<NovelShelf> by
JsonSerializer(NovelShelf(), NovelShelf.serializer(), "novels")

/** Saved novels and reading places on this phone. */
internal class NovelLibrary(
    private val store: DataStore<NovelShelf>,
    private val clock: Clock = Clock.systemDefaultZone()
) {
    val shelf = store.data

    fun today(): Long = LocalDate.now(clock).toEpochDay()

    suspend fun edit(
        seed: NovelRecord,
        change: (NovelRecord) -> NovelRecord
    ) {
        val _ = store.updateData { it.edit(seed, change) }
    }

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

    suspend fun clearHistory() {
        val _ = store.updateData { it.withoutHistory() }
    }

    /**
     * Ask each saved novel for new chapters, as often as a person chose.
     *
     * @param count Chapters that a source lists now, or null when a
     *   source cannot tell.
     */
    suspend fun check(count: suspend (NovelKey) -> Int?) {
        val now = clock.millis()
        val old = shelf.first()
        val wait = old.checks.intervalMs
        if (wait == null || now - old.checkedAtMs in 0..<wait) return
        val _ = store.updateData { it.copy(checkedAtMs = now) }
        for (novel in old.saved) {
            val total = count(novel.key) ?: continue
            val _ = store.updateData { it.counted(novel.key, total) }
        }
    }
}

private fun NovelShelf.counted(key: NovelKey, count: Int) = copy(
    novels = novels.map { if (it.key == key) it.counted(count) else it }
)

/** Describe this novel for a shelf that may not know it yet. */
internal fun NovelPage.record(sourceName: String) =
    NovelRecord(NovelKey(source, path), name, sourceName, cover)

internal fun NovelRecord.page() =
    NovelPage(key.source, key.path, name, cover)
