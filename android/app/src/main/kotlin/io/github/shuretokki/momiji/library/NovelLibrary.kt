package io.github.shuretokki.momiji.library

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.storage.JsonSerializer
import io.github.shuretokki.momiji.storage.recoveringDataStore
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

/**
 * Store saved novels and reading places on this phone.
 *
 * @param store Persistent shelf that supplies and accepts edits.
 * @param clock Clock and time zone for reading days and check times.
 * @param colorStore Device-only store, or null to omit saved colors.
 */
internal class NovelLibrary(
    private val store: DataStore<NovelShelf>,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val colorStore: DataStore<CoverColors>? = null
) {
    private val shelvesWithKinds = store.data.map { shelf ->
        shelf.copy(
            novels = shelf.novels.map {
                it.copy(sourceKind = shelf.sourceKind(it.key.source))
            }
        )
    }
    val shelf = colorStore?.let { local ->
        val flow = local.data.catch {
            if (it is IOException) emit(CoverColors()) else throw it
        }
        shelvesWithKinds.combine(flow) { shelf, saved ->
            val byKey = saved.entries.associateBy { it.key }
            shelf.copy(
                novels = shelf.novels.map { novel ->
                    val color = byKey[novel.key]?.color
                    novel.copy(
                        coverColor = color.takeIf {
                            it?.address == novel.cover
                        }
                    )
                }
            )
        }
    } ?: shelvesWithKinds
    private val checkLock = Mutex()

    /**
     * Find today's local date for counting and ranking reading days.
     *
     * @return Local date as days since January 1, 1970.
     */
    fun today(): Long = LocalDate.now(clock).toEpochDay()

    /**
     * Save a single record edit against this library's latest shelf.
     *
     * Drop records that have neither a bookmark nor a reading place.
     *
     * @param seed Novel identity and fresh display data.
     * @param change Edit to apply to this novel's record.
     * @throws java.io.IOException If a shelf read or write fails.
     */
    suspend fun edit(
        seed: NovelRecord,
        change: (NovelRecord) -> NovelRecord
    ) = updateShelf { it.edit(seed, change) }

    /**
     * Save reading progress and count today as a reading day.
     *
     * @param seed Novel identity and fresh display data.
     * @param at Chapter and position to resume from.
     * @param finished Additional chapter paths read to completion.
     * @param learned Format learned while reading, or null if unknown.
     * @throws java.io.IOException If a shelf read or write fails.
     */
    suspend fun read(
        seed: NovelRecord,
        at: ReadingPlace,
        finished: Set<ChapterPath>,
        learned: TitleKind?
    ) = edit(seed) {
        it.read(at, clock.millis(), today(), finished, learned)
    }

    /**
     * Store source details when a reader opens a kept novel.
     *
     * A full list clears its new chapter count and can fill in older
     * reading progress. Visits alone add no shelf record.
     *
     * @param seed Novel identity and fresh display data.
     * @param page Source reply with details and chapter links.
     * @throws java.io.IOException If a shelf read or write fails.
     */
    suspend fun look(seed: NovelRecord, page: SourceNovel) =
        edit(seed) {
            if (!it.kept) return@edit it
            val info = page.details()
            val novel = it.withDetails(info)
            info.chapterCount?.let { count ->
                novel.withLegacyFinished(page.chapters).looked(count)
            } ?: novel
        }

    /**
     * Save how often to check saved novels for new chapters.
     *
     * @param rate Minimum wait between checks, or Off to stop checking.
     * @throws java.io.IOException If a shelf read or write fails.
     */
    suspend fun checkEvery(rate: CheckRate) =
        updateShelf { it.copy(checks = rate) }

    /**
     * Apply a shelf edit against stored data in one transaction.
     *
     * @param change Edit to save against that shelf.
     * @throws java.io.IOException If a shelf read or write fails.
     */
    suspend fun updateShelf(change: (NovelShelf) -> NovelShelf) {
        val _ = store.updateData { change(it) }
    }

    /**
     * Save samples whose addresses match covers on this shelf.
     *
     * Drop saved samples when covers change or records leave this shelf.
     *
     * @param samples Colors drawn from earlier shelf snapshots.
     * @throws IOException If a local store read or write fails.
     */
    suspend fun saveCoverColors(
        samples: Map<NovelKey, SavedCoverColor>
    ) {
        val local = colorStore ?: return
        val _ = local.updateData { saved ->
            val byKey = saved.entries.associate { it.key to it.color }
            CoverColors(
                store.data.first().novels.mapNotNull { novel ->
                    val color = samples[novel.key].takeIf {
                        it?.address == novel.cover
                    }
                        ?: byKey[novel.key].takeIf {
                            it?.address == novel.cover
                        }
                    color?.let { CoverColorEntry(novel.key, it) }
                }
            )
        }
    }

    /**
     * Save each answer before checking another novel.
     *
     * Skip this run if another check is active. A failed request still
     * updates its check time if its novel is still saved.
     *
     * @param fetchDetails Load novel details. Return null on failure.
     * @throws java.io.IOException If a shelf read or write fails.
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

private fun NovelRecord.withDetails(info: NovelDetails) = copy(
    genres = info.genres,
    completed = info.completed,
    saidKind = info.kind ?: saidKind
)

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

internal const val SHELF_FILE = "novels.json"

internal val Context.novelStore by recoveringDataStore(
    SHELF_FILE,
    NovelShelfSerializer
)

internal object NovelShelfSerializer : Serializer<NovelShelf> by
JsonSerializer(NovelShelf(), NovelShelf.serializer(), "novels")

/**
 * Give a shelf enough display data to add a novel for a first time.
 *
 * @param sourceName Source label to display without loading its plugin.
 * @return Seed record with no bookmark or reading progress.
 */
internal fun NovelPage.record(sourceName: String) =
    NovelRecord(NovelKey(source, path), name, sourceName, cover)

/**
 * Build a novel route from shelf data without loading its source.
 *
 * @return Route with display data and any declared or learned format.
 */
internal fun NovelRecord.page() =
    NovelPage(key.source, key.path, name, cover, knownKind)
