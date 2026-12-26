package io.github.shuretokki.sonnet.home

import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.plugin.HealthState
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.source

private const val MAX_SOURCES = 4
private const val MIXED_PER_SOURCE = 4
private const val MIXED_FROM_ONE_SOURCE = 8
private const val MIN_RAIL_NOVELS = 3
private const val MAX_RAIL_NOVELS = 15
private const val MAX_TITLES = 5

/**
 * Choose sources that Home asks for novels.
 *
 * Sources that a person reads most come first. One place goes to
 * another source, which changes each day.
 *
 * @param installed Every installed source.
 * @param shelf Reading history on this phone.
 * @param today Days since 1970.
 * @return At most four sources. Broken ones appear only when all are.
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

/**
 * Pick novels that a person has not started or saved.
 *
 * @param offers Popular novels by source.
 * @param shelf Novels to leave out, and reading history for order.
 * @param today Days since 1970.
 * @return A mix that takes turns between sources, then what is left of
 *   each source. No novel appears twice. A source without covers gives
 *   a short list and stays out of that mix.
 */
internal fun suggest(
    offers: List<Popular>,
    shelf: NovelShelf,
    today: Long
): Suggestions {
    val known = shelf.novels.mapTo(mutableSetOf()) { it.key }
    val open = offers
        .sortedByDescending { shelf.use(it.plugin.source, today) }
        .map { p ->
            p.novels.map { Offer(p.plugin, it) }
                .filter { it.key !in known }
        }
    val covered = open.map { row -> row.filter { it.link.hasCover } }
        .filter { it.isNotEmpty() }
    val share = if (covered.size == 1) {
        MIXED_FROM_ONE_SOURCE
    } else {
        MIXED_PER_SOURCE
    }
    val mixed = (0 until share).flatMap { turn ->
        covered.mapNotNull { it.getOrNull(turn) }
    }
    val pictures = covered.map { it.drop(share).take(MAX_RAIL_NOVELS) }
        .filter { it.size >= MIN_RAIL_NOVELS }
    val titles = open.filter { row -> row.none { it.link.hasCover } }
        .filter { it.isNotEmpty() }.map { it.take(MAX_TITLES) }
    val rails = (pictures + titles).map(::rail)
    val daily = if (shelf.history.isEmpty() || rails.isEmpty()) {
        rails
    } else {
        // an order by reading would change this row within a day.
        val fixed = rails.sortedBy { it.plugin.source.toString() }
        listOf(fixed[today.mod(fixed.size)])
    }
    return Suggestions(mixed, daily)
}

private fun rail(row: List<Offer>) =
    Popular(row[0].plugin, row.map { it.link })
