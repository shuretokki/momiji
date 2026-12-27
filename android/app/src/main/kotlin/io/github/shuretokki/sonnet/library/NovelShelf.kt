package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.plugin.ChapterLink
import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.TitleKind
import kotlin.math.pow
import kotlinx.serialization.Serializable

@Serializable
internal data class NovelShelf(
    val novels: List<NovelRecord> = emptyList(),
    val checks: CheckRate = CheckRate.Hourly
) {
    val history get() = novels.filter { it.place != null }
        .sortedByDescending { it.readAtMs }
    val current get() = history.firstOrNull()
    val saved get() = novels.filter { it.saved }
        .sortedWith(
            compareByDescending<NovelRecord> { it.pinned }
                .thenBy { it.name.lowercase() }
        )
    val fresh get() = saved.filter { it.newCount > 0 }
    val unread get() = saved.filter { it.place == null }

    /** Weigh how much a person reads from one source. */
    fun use(source: SourceKey, today: Long): Double =
        history.filter { it.key.source == source }
            .sumOf { it.habit(today) }

    fun find(key: NovelKey) = novels.find { it.key == key }

    /** Forget all reading, and keep saved novels. */
    fun withoutHistory() =
        copy(novels = novels.map { it.forgotten() }.filter { it.kept })

    /** Rank started novels by pins, then by recent and frequent use. */
    fun reading(today: Long): List<NovelRecord> = history.sortedWith(
        compareByDescending<NovelRecord> { it.pinned }
            .thenByDescending { it.habit(today) }
    )

    /**
     * Change one novel, and drop it once nothing keeps it.
     *
     * @param seed Record to start from when this novel is unknown.
     * @param change New record from an old one.
     * @return Shelf with that change.
     */
    fun edit(
        seed: NovelRecord,
        change: (NovelRecord) -> NovelRecord
    ): NovelShelf {
        val old = find(seed.key)
        val base = old?.copy(
            name = seed.name,
            sourceName = seed.sourceName,
            cover = seed.cover ?: old.cover
        ) ?: seed
        val rest = novels.filter { it.key != seed.key }
        val next = change(base)
        return copy(novels = if (next.kept) rest + next else rest)
    }
}

private const val HOUR_MS = 3_600_000L
internal const val DAY_MS = 86_400_000L

/** How often saved novels are checked for new chapters. */
@Serializable
internal enum class CheckRate(val intervalMs: Long?) {
    Off(null),
    Hourly(HOUR_MS),
    Daily(DAY_MS)
}

private const val HALF_LIFE_DAYS = 7.0
private const val MAX_READ_DAYS = 30

/**
 * Novel that a person saved or started.
 *
 * @property readDays Days with reading, as days since 1970, oldest first.
 * @property seenCount Chapters listed when a person last looked. Null
 *   until a full list was seen.
 * @property newCount Chapters added since then.
 * @property finished Paths of chapters read to their end.
 * @property tracksFinished Whether [finished] is complete. False for a
 *   novel started before Sonnet kept it.
 */
@Serializable
internal data class NovelRecord(
    val key: NovelKey,
    val name: String,
    val sourceName: String,
    val cover: String? = null,
    val saved: Boolean = false,
    val pinned: Boolean = false,
    val place: ReadingPlace? = null,
    val readAtMs: Long = 0,
    val readDays: List<Long> = emptyList(),
    val seenCount: Int? = null,
    val newCount: Int = 0,
    val finished: Set<ChapterPath> = emptySet(),
    val tracksFinished: Boolean = false,
    val checkedAtMs: Long = 0,
    val genres: List<String> = emptyList(),
    val completed: Boolean = false,
    val saidKind: TitleKind? = null,
    val learnedKind: TitleKind? = null
) {
    val kept get() = saved || place != null
    val kind get() = saidKind ?: learnedKind
    val isComic get() = kind == TitleKind.Comic

    /** Weigh reading days, where a day loses half its weight weekly. */
    fun habit(today: Long): Double = readDays.sumOf {
        0.5.pow((today - it).coerceAtLeast(0) / HALF_LIFE_DAYS)
    }

    fun read(
        at: ReadingPlace,
        nowMs: Long,
        today: Long,
        finished: Set<ChapterPath> = emptySet(),
        learned: TitleKind? = null
    ) = copy(
        place = at,
        readAtMs = nowMs,
        readDays = (readDays - today + today).takeLast(MAX_READ_DAYS),
        finished = this.finished + finished,
        tracksFinished = tracksFinished || place?.sample != false,
        learnedKind = when (learned) {
            TitleKind.Comic -> learned
            TitleKind.Novel -> learnedKind ?: learned
            null -> learnedKind
        }
    )

    /** Leave out where and when this novel was read. */
    fun forgotten() = copy(
        place = null,
        readAtMs = 0,
        readDays = emptyList(),
        finished = emptySet(),
        tracksFinished = true
    )

    fun looked(count: Int) = copy(seenCount = count, newCount = 0)

    /** Compare a fresh chapter count with what a person has seen. */
    fun counted(count: Int): NovelRecord = if (seenCount == null) {
        looked(count)
    } else {
        copy(newCount = (count - seenCount).coerceAtLeast(0))
    }
}

/**
 * Count chapters before an old reading place as read, once.
 *
 * @param chapters Full chapter list of this novel, oldest first.
 */
internal fun NovelRecord.withLegacyFinished(
    chapters: List<ChapterLink>
): NovelRecord {
    val at = place?.takeUnless { it.sample }
    if (tracksFinished || at == null) return this
    val idx = chapters.indexOfFirst { it.path == at.path }
    return if (idx >= 0) {
        copy(
            finished = finished + chapters.take(idx).map { it.path },
            tracksFinished = true
        )
    } else {
        this
    }
}

@Serializable
internal data class NovelKey(val source: SourceKey, val path: NovelPath)

/**
 * Point where reading stopped.
 *
 * @property path Chapter address within its source.
 * @property listPage Page of a chapter list that holds this chapter.
 * @property item Index of a first visible paragraph.
 * @property offsetPx Distance scrolled into that paragraph.
 * @property sample Whether a person only looked into this chapter,
 *   before really starting its novel.
 */
@Serializable
internal data class ReadingPlace(
    val path: ChapterPath,
    val name: String,
    val listPage: Int,
    val item: Int = 0,
    val offsetPx: Int = 0,
    val sample: Boolean = false
)
