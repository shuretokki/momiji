package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import kotlin.math.pow
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Serializable
internal data class NovelShelf(
    val novels: List<NovelRecord> = emptyList(),
    val checks: CheckRate = CheckRate.Hourly
) {
    val history get() = novels.filter { it.hasHistory }
        .sortedByDescending { it.readAtMs }
    val current get() = history.firstOrNull { it.place != null }
    val saved get() = novels.filter { it.saved }
        .sortedWith(
            compareByDescending<NovelRecord> { it.pinned }
                .thenBy { it.name.lowercase() }
        )
    val fresh get() = saved.filter { it.newCount > 0 }
    val unread get() = saved.filter { it.place == null }

    private val sourceKinds by lazy {
        novels.groupBy { it.key.source }.mapValues { (_, group) ->
            val known = group.mapNotNull { it.knownKind }.toSet()
            if (known == setOf(TitleKind.Comic)) {
                TitleKind.Comic
            } else {
                TitleKind.Novel
            }
        }
    }

    /**
     * Infer a source's format from its declared or learned kinds.
     *
     * @param source Plugin that serves these titles.
     * @return Comic if at least one format is known and all known
     *     formats are Comic. Return Novel otherwise.
     */
    fun sourceKind(source: SourceKey): TitleKind =
        sourceKinds[source] ?: TitleKind.Novel

    /**
     * Weigh how much a person reads from one source.
     *
     * @param source Source whose reading history counts.
     * @param today Local date as days since January 1, 1970.
     * @return Sum of reading weights for this source, or zero if none.
     */
    fun use(source: SourceKey, today: Long): Double =
        history.filter { it.key.source == source }
            .sumOf { it.habit(today) }

    /**
     * Look up a saved or started novel by source and path.
     *
     * @param key Identity of a novel on its source.
     * @return Matching record, or null when this shelf has none.
     */
    fun find(key: NovelKey) = novels.find { it.key == key }

    /**
     * Forget all reading, and keep saved novels.
     *
     * @return Shelf copy with reading places, completed chapters and
     *     elapsed time cleared. Unsaved novels drop out.
     */
    fun withoutHistory() =
        copy(novels = novels.map { it.forgotten() }.filter { it.kept })

    /**
     * Rank started novels by pins, then by recent and frequent use.
     *
     * @param today Local date as days since January 1, 1970.
     * @return Ranked records, or an empty list without reading history.
     */
    fun reading(today: Long): List<NovelRecord> = history
        .filter { it.place != null }
        .sortedWith(
            compareByDescending<NovelRecord> { it.pinned }
                .thenByDescending { it.habit(today) }
        )

    /**
     * Edit a novel and drop its record if unsaved and without history.
     *
     * For a known novel, use fresh display names and keep its old cover
     * when a new one is absent.
     *
     * @param seed Novel identity and fresh display data.
     * @param change Edit to apply to this novel's record.
     * @return Shelf copy that keeps this novel when a bookmark or
     *     reading history exists.
     */
    fun edit(
        seed: NovelRecord,
        change: (NovelRecord) -> NovelRecord
    ): NovelShelf {
        val old = find(seed.key)
        val addr = seed.cover ?: old?.cover
        val base = old?.copy(
            name = seed.name,
            sourceName = seed.sourceName,
            cover = addr,
            coverColor = old.coverColor.takeIf { addr == old.cover }
        ) ?: seed
        val rest = novels.filter { it.key != seed.key }
        val next = change(base)
        return copy(novels = if (next.kept) rest + next else rest)
    }
}

private const val HOUR_MS = 3_600_000L
internal const val DAY_MS = 86_400_000L

/**
 * Set a minimum wait between chapter checks for saved novels.
 *
 * @property intervalMs Minimum wait in milliseconds, or null to disable
 *     checks.
 */
@Serializable
internal enum class CheckRate(val intervalMs: Long?) {
    Off(null),
    Hourly(HOUR_MS),
    Daily(DAY_MS)
}

private const val HALF_LIFE_DAYS = 7.0
internal const val MAX_READ_DAYS = 30

/**
 * Keep a novel's reading history and last known source details.
 *
 * @property key Identity across sources and paths.
 * @property name Novel title to display.
 * @property sourceName Source name to show without loading its plugin.
 * @property cover Cover address, or null if none is known.
 * @property saved Whether this novel stays on saved lists.
 * @property pinned Whether this novel ranks above unpinned novels.
 * @property place Latest reading place, or null if none is kept.
 * @property readAtMs Last read time in Unix milliseconds, or zero if
 *     none is recorded.
 * @property readDays Days since 1970 with reading, oldest first.
 * @property seenCount Chapters listed when a person last looked. Null
 *     means no baseline is known.
 * @property newCount Chapters added beyond that baseline.
 * @property finished Paths of chapters read to their end.
 * @property tracksFinished Whether [finished] needs no legacy backfill.
 * @property checkedAtMs Last check attempt in Unix milliseconds.
 *     Zero means no recorded check.
 * @property genres Source genre labels, empty when none are known.
 * @property completed Whether this source reports a finished novel.
 * @property saidKind Format reported by this source, or null if absent.
 * @property learnedKind Format from chapters, or null if unknown.
 * @property readingDurationMs Total milliseconds with visible content.
 * @property coverColor Local color sample, or null when unknown.
 * @property sourceKind Inferred source format. This field stays in
 *     memory.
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
    val learnedKind: TitleKind? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    val readingDurationMs: Long = 0,
    @Transient val coverColor: SavedCoverColor? = null,
    @Transient val sourceKind: TitleKind = TitleKind.Novel
) {
    val hasHistory get() = place != null || readingDurationMs > 0
    val kept get() = saved || hasHistory
    val knownKind get() = saidKind ?: learnedKind
    val kind get() = knownKind ?: sourceKind
    val isComic get() = kind == TitleKind.Comic
    val loadingColor get() = coverColor?.takeIf { it.address == cover }
        ?.argb

    /**
     * Weigh reading days with a half-life of [HALF_LIFE_DAYS] days.
     *
     * @param today Local date as days since January 1, 1970.
     * @return Sum of daily weights, or zero without reading days. Each
     *     day on or after today counts as one.
     */
    fun habit(today: Long): Double = readDays.sumOf {
        0.5.pow((today - it).coerceAtLeast(0) / HALF_LIFE_DAYS)
    }

    /**
     * Keep a new reading place and add to this novel's reading history.
     *
     * Record one entry per day and keep up to [MAX_READ_DAYS] entries.
     * A comic detection takes priority over an earlier format guess.
     *
     * @param at Chapter and position to resume from.
     * @param nowMs Read time in Unix milliseconds.
     * @param today Local date as days since January 1, 1970.
     * @param finished Additional chapter paths read to completion.
     * @param learned Format learned while reading, or null if unknown.
     * @return Record copy with updated progress and any learned format.
     */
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
            TitleKind.Novel, null -> learnedKind ?: learned
        }
    )

    /**
     * Leave out where, when and for how long this novel was read.
     *
     * @return Record copy with reading history cleared.
     */
    fun forgotten() = copy(
        place = null,
        readAtMs = 0,
        readDays = emptyList(),
        readingDurationMs = 0,
        finished = emptySet(),
        tracksFinished = true
    )

    /**
     * Mark a full chapter list as seen and clear its new chapter badge.
     *
     * @param count Number of chapters in a full list.
     * @return Record copy with this count as its comparison baseline.
     */
    fun looked(count: Int) = copy(seenCount = count, newCount = 0)

    /**
     * Compare a fresh chapter count with what a person has seen.
     *
     * @param count Number of chapters reported in a full list.
     * @return Record copy with a nonnegative new chapter count. If no
     *     baseline exists, set one and count zero new chapters.
     */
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
 * @return Record with earlier chapters marked read if its saved place
 *     matches. Return this record for a sample, missing place, missing
 *     chapter, or a record that already tracks read chapters.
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
 * Keep enough detail to return to a chapter and resume scrolling.
 *
 * @property path Chapter address within its source.
 * @property name Chapter title to display on reading shortcuts.
 * @property listPage Page of a chapter list that holds this chapter.
 * @property item Zero-based index of a first visible content block.
 * @property offsetPx Distance scrolled into that block in pixels.
 * @property sample Whether a person only looked into this chapter,
 *     before really starting its novel.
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
