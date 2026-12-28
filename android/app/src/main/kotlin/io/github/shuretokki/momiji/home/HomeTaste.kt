package io.github.shuretokki.momiji.home

import io.github.shuretokki.momiji.library.NovelShelf

/**
 * Weigh genres by recent reading to guide Home recommendations.
 *
 * Each novel splits its weight across its distinct nonblank genres.
 *
 * @param shelf Reading records with genre tags.
 * @param today Local date as days since January 1, 1970.
 * @return Lowercase, trimmed genres with positive weights up to 1,
 *     or an empty map if no genre has any reading weight.
 */
internal fun genreWeights(
    shelf: NovelShelf,
    today: Long
): Map<String, Double> {
    val weights = mutableMapOf<String, Double>()
    for (novel in shelf.history) {
        val genres = novel.genres.map(::genreKey).distinct()
            .filter(String::isNotEmpty)
        val share = novel.habit(today) / genres.size.coerceAtLeast(1)
        if (share <= 0.0) continue
        for (genre in genres) {
            weights.merge(genre, share, Double::plus)
        }
    }
    val peak = weights.values.maxOrNull() ?: return emptyMap()
    return weights.mapValues { it.value / peak }
}

private fun genreKey(genre: String) = genre.trim().lowercase()

private const val EXPLORATION_INTERVAL_PICKS = 5
private const val MAX_SOURCE_STREAK = 2

/**
 * Rank Home picks by taste and make room for unfamiliar genres.
 *
 * When alternatives remain, limit consecutive picks from one source.
 *
 * @param rows Candidate novels grouped by source.
 * @param taste Weights from [genreWeights], or empty for unknown taste.
 * @param cache Genre lookups for candidates.
 * @param limit Maximum number of picks. Use zero to return none.
 * @return Picks with reasons in display order, empty when none fit.
 */
internal fun rankPicks(
    rows: List<List<Offer>>,
    taste: Map<String, Double>,
    cache: HomeCache,
    limit: Int
): List<Offer> {
    val genres = cache.genres.associate { it.key to it.genres }
    val ranked = rows.flatten().map { offer ->
        offer.score(genres[offer.key].orEmpty(), taste)
    }.sortedByDescending { it.score }.map { it.offer }.toMutableList()
    return buildList {
        repeat(limit) { i ->
            val skip = lastOrNull()?.source?.takeIf { src ->
                size >= MAX_SOURCE_STREAK &&
                    takeLast(MAX_SOURCE_STREAK).all { it.source == src }
            }
            val open = ranked.filter { it.source != skip }
                .ifEmpty { ranked }
            val isDue = (i + 1) % EXPLORATION_INTERVAL_PICKS == 0
            val next = open.firstOrNull {
                (it.reason == PickReason.Different) == isDue
            } ?: open.firstOrNull() ?: return@buildList
            add(next)
            val _ = ranked.remove(next)
        }
    }
}

private const val POPULARITY_BONUS = 0.05

private data class ScoredPick(val offer: Offer, val score: Double)

private fun Offer.score(
    genres: List<String>,
    taste: Map<String, Double>
): ScoredPick {
    val matches = genres.map(String::trim).filter(String::isNotEmpty)
        .distinctBy(::genreKey)
        .map { it to (taste[genreKey(it)] ?: 0.0) }
        .sortedByDescending { it.second }.take(2)
    val best = matches.firstOrNull()
    val reason = when {
        best == null || taste.isEmpty() -> PickReason.Popular
        best.second > 0.0 -> PickReason.Read(best.first)
        else -> PickReason.Different
    }
    val sum = matches.sumOf { it.second }
    val mean = sum / matches.size.coerceAtLeast(1)
    return ScoredPick(
        copy(reason = reason),
        mean + POPULARITY_BONUS / popularRank
    )
}

internal sealed interface PickReason {
    data class Read(val genre: String) : PickReason

    data object Different : PickReason

    data object Popular : PickReason
}
