package io.github.shuretokki.sonnet.library

import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.plugin.TitleKind

private const val MAX_CHECKS = 20

internal fun NovelShelf.due(now: Long): List<NovelRecord> {
    val rate = checks.intervalMs ?: return emptyList()
    return novels.filter { it.saved && it.due(now, rate) }
        .sortedByDescending { it.readAtMs }.take(MAX_CHECKS)
}

private const val RECENT_READ_MS = 14 * DAY_MS
private const val COMPLETED_WAIT_MS = 7 * DAY_MS

private fun NovelRecord.due(now: Long, rate: Long): Boolean {
    val wait = when {
        completed -> COMPLETED_WAIT_MS
        readAtMs != 0L && now - readAtMs <= RECENT_READ_MS -> rate
        else -> DAY_MS
    }
    return now - checkedAtMs !in 0..<maxOf(wait, rate)
}

private const val MAX_GENRES = 12

internal fun SourceNovel.details() = NovelDetails(
    chapters.distinctBy { it.path }.size.takeIf {
        (totalPages ?: 1) <= 1
    },
    genres.orEmpty().split(',').map(String::trim)
        .filter(String::isNotEmpty).distinctBy { it.lowercase() }
        .take(MAX_GENRES),
    isCompletedStatus(status),
    kind
)

internal fun isCompletedStatus(status: String?): Boolean = when (
    status?.trim()?.lowercase()
) {
    "completed", "complete", "finished" -> true
    else -> false
}

internal data class NovelDetails(
    val chapterCount: Int?,
    val genres: List<String>,
    val completed: Boolean,
    val kind: TitleKind? = null
)
