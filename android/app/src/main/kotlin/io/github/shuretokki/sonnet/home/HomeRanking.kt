package io.github.shuretokki.sonnet.home

import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.plugin.HealthState
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.source

private const val MAX_SOURCES = 4

/**
 * Choose sources that Home asks for novels.
 *
 * Sources that a person reads most come first. When candidates exceed
 * [MAX_SOURCES], one place goes to another source, which changes each
 * day.
 *
 * @param installed Every installed source.
 * @param shelf Reading history on this phone.
 * @param today Local date as days since January 1, 1970.
 * @return Up to [MAX_SOURCES] sources, or none if none are installed.
 *     Sources marked failed qualify only if all sources have failed.
 */
internal fun homeSources(
    installed: List<InstalledPlugin>,
    shelf: NovelShelf,
    today: Long
): List<InstalledPlugin> {
    val ranked = installed
        .filter { it.health?.state != HealthState.Failed }
        .ifEmpty { installed }
        .sortedByDescending { shelf.use(it.source, today) }
    if (ranked.size <= MAX_SOURCES) return ranked
    val rest = ranked.drop(MAX_SOURCES - 1)
    return ranked.take(MAX_SOURCES - 1) +
        rest[today.mod(rest.size)]
}

private const val MIXED_PER_SOURCE = 4
private const val MIXED_FROM_ONE_SOURCE = 8

/**
 * Pick novels outside a person's shelf and hidden list.
 *
 * Without reading history, alternate sources for cover picks. With
 * history, rank by taste and show at most one popular row per day.
 *
 * @param offers Popular novels by source.
 * @param shelf Novels to leave out, and reading history for order.
 * @param today Local date as days since January 1, 1970.
 * @param cache Learned genres and hidden novels.
 * @return Cover picks and popular rows, empty when no offers qualify.
 *     A source without covers contributes only a short title list.
 */
internal fun suggest(
    offers: List<Popular>,
    shelf: NovelShelf,
    today: Long,
    cache: HomeCache = HomeCache()
): Suggestions {
    val known = cache.hiddenKeys + shelf.novels.map { it.key }
    val open = offers
        .sortedWith(
            compareByDescending<Popular> {
                shelf.use(it.plugin.source, today)
            }.thenBy { it.plugin.source.toString() }
        )
        .map { p ->
            p.novels.distinctBy { it.path }.mapIndexed { i, n ->
                Offer(p.plugin, n, popularRank = i + 1)
            }.filter { it.key !in known }
        }
    val covered = open.map { row -> row.filter { it.link.hasCover } }
        .filter { it.isNotEmpty() }
    val share = if (covered.size == 1) {
        MIXED_FROM_ONE_SOURCE
    } else {
        MIXED_PER_SOURCE
    }
    val mixed = if (shelf.history.isEmpty()) {
        (0 until share).flatMap { turn ->
            covered.mapNotNull { it.getOrNull(turn) }
        }
    } else {
        val limit = share * covered.size
        rankPicks(covered, genreWeights(shelf, today), cache, limit)
    }
    return Suggestions(mixed, popularRails(open, mixed, shelf, today))
}

private const val MIN_RAIL_NOVELS = 3
private const val MAX_RAIL_NOVELS = 15
private const val MAX_TITLES = 5

private fun popularRails(
    open: List<List<Offer>>,
    mixed: List<Offer>,
    shelf: NovelShelf,
    today: Long
): List<Popular> {
    val used = mixed.map { it.key }.toSet()
    val pictures = open.map { row ->
        row.filter { it.link.hasCover && it.key !in used }
            .take(MAX_RAIL_NOVELS)
    }
        .filter { it.size >= MIN_RAIL_NOVELS }
    val titles = open.filter { row -> row.none { it.link.hasCover } }
        .filter { it.isNotEmpty() }.map { it.take(MAX_TITLES) }
    val rails = (pictures + titles).map(::rail)
    return if (shelf.history.isEmpty() || rails.isEmpty()) {
        rails
    } else {
        // an order by reading would change this row within a day.
        val fixed = rails.sortedBy { it.plugin.source.toString() }
        listOf(fixed[today.mod(fixed.size)])
    }
}

private fun rail(row: List<Offer>) =
    Popular(row[0].plugin, row.map { it.link })
