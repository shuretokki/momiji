package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.OWN_FILES
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.element
import io.kotest.property.arbitrary.enum
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.list
import io.kotest.property.arbitrary.long
import io.kotest.property.arbitrary.map
import io.kotest.property.arbitrary.orNull

// quotes, line breaks, mixed scripts and surrogate pairs.
private val names = listOf(
    "Novel",
    "",
    "  ",
    """"quoted" \ back""",
    "two\nlines\ttab",
    "Cerita Rakyat: Sang Kancil",
    "転生したら本だった",
    "رواية قصيرة",
    "Maple 🍁👩‍👩‍👧",
    "long ".repeat(40)
)

// a small pool makes two sides of a merge share titles and chapters.
private val keys = listOf(
    SourceKey("https://list.example/a.json", "one"),
    SourceKey("https://list.example/b.json", "one"),
    SourceKey(OWN_FILES, "one")
).flatMap { source ->
    listOf("/n", "/m", "/ö 🍁?q=\"1\"").map {
        NovelKey(source, NovelPath(it))
    }
}
private val chapters = listOf("/1", "/2", "/章", "/a b").map(
    ::ChapterPath
)

// a short range makes two sides read at one same moment.
private val readTimes = 0L..4L
private val days = 0L..80L

private val places = arbitrary {
    ReadingPlace(
        path = Arb.element(chapters).bind(),
        name = Arb.element(names).bind(),
        listPage = Arb.int(1..Int.MAX_VALUE).bind(),
        item = Arb.int(0..Int.MAX_VALUE).bind(),
        offsetPx = Arb.int(0..Int.MAX_VALUE).bind(),
        sample = Arb.boolean().bind()
    )
}

/** Shelf rows as Momiji stores them, device-only fields included. */
internal val records = arbitrary {
    val place = places.orNull(0.3).bind()
    NovelRecord(
        key = Arb.element(keys).bind(),
        name = Arb.element(names).bind(),
        sourceName = Arb.element(names).bind(),
        cover = Arb.element(names).orNull().bind(),
        saved = Arb.boolean().bind(),
        pinned = Arb.boolean().bind(),
        place = place,
        readAtMs = if (place == null) 0 else Arb.long(readTimes).bind(),
        readDays = Arb.list(Arb.long(days), 0..MAX_READ_DAYS).bind()
            .distinct().sorted(),
        seenCount = Arb.int(0..9).orNull().bind(),
        newCount = Arb.int(0..9).bind(),
        finished = Arb.list(Arb.element(chapters), 0..4).bind()
            .toSet(),
        tracksFinished = Arb.boolean().bind(),
        checkedAtMs = Arb.long(readTimes).bind(),
        genres = Arb.list(Arb.element(names), 0..2).bind(),
        completed = Arb.boolean().bind(),
        saidKind = Arb.enum<TitleKind>().orNull().bind(),
        learnedKind = Arb.enum<TitleKind>().orNull().bind(),
        readingDurationMs = Arb.element(
            0L,
            1L,
            300L,
            1000 * 366 * DAY_MS
        ).bind()
    )
}

/** Stored rows, fewer at a time when a failing case shrinks. */
internal val rows = Arb.list(records, 0..8)

// a real shelf drops a title with no bookmark and no history.
internal fun NovelRecord.holdsSomething() =
    saved || place != null || readingDurationMs > 0

/** Shelves that hold each kept title once, as a real shelf does. */
internal val shelves = rows.map { list ->
    NovelShelf(
        list.filter { it.holdsSomething() }.distinctBy { it.key }
    )
}
