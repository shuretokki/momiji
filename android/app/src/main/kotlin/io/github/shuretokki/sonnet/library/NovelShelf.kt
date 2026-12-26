package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.plugin.SourceKey
import kotlin.math.pow
import kotlinx.serialization.Serializable

private const val HALF_LIFE_DAYS = 7.0
private const val MAX_READ_DAYS = 30

@Serializable
internal data class NovelKey(val source: SourceKey, val path: String)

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
    val path: String,
    val name: String,
    val listPage: Int,
    val item: Int = 0,
    val offsetPx: Int = 0,
    val sample: Boolean = false
)

/**
 * Novel that a person saved or started.
 *
 * @property readDays Days with reading, as days since 1970, oldest first.
 * @property seenCount Chapters listed when a person last looked. Null
 *   until a full list was seen.
 * @property newCount Chapters added since then.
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
    val newCount: Int = 0
) {
    val kept get() = saved || place != null

    /** Weigh reading days, where a day loses half its weight weekly. */
    fun habit(today: Long): Double = readDays.sumOf {
        0.5.pow((today - it).coerceAtLeast(0) / HALF_LIFE_DAYS)
    }

    fun read(at: ReadingPlace, nowMs: Long, today: Long) = copy(
        place = at,
        readAtMs = nowMs,
        readDays = (readDays - today + today).takeLast(MAX_READ_DAYS)
    )

    /** Leave out where and when this novel was read. */
    fun forgotten() = copy(place = null, readDays = emptyList())

    fun looked(count: Int) = copy(seenCount = count, newCount = 0)

    /** Compare a fresh chapter count with what a person has seen. */
    fun counted(count: Int): NovelRecord = if (seenCount == null) {
        looked(count)
    } else {
        copy(newCount = (count - seenCount).coerceAtLeast(0))
    }
}

private const val HOUR_MS = 3_600_000L
private const val DAY_MS = 86_400_000L

/** How often saved novels are checked for new chapters. */
@Serializable
internal enum class CheckRate(val intervalMs: Long?) {
    Off(null),
    Hourly(HOUR_MS),
    Daily(DAY_MS)
}

@Serializable
internal data class NovelShelf(
    val novels: List<NovelRecord> = emptyList(),
    val checkedAtMs: Long = 0,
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
