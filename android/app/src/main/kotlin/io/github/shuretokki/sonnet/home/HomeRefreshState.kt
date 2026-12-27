package io.github.shuretokki.sonnet.home

import io.github.shuretokki.sonnet.library.NovelShelf
import io.github.shuretokki.sonnet.library.due
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

internal sealed interface HomeRefreshState {
    data object Idle : HomeRefreshState

    data class Checking(val manual: Boolean, val sites: Int? = null) :
        HomeRefreshState

    class Finished(val result: RefreshResult, val count: Int = 0) :
        HomeRefreshState
}

internal enum class RefreshResult { Found, Failed, UpToDate }

private const val AUTO_PILL_MS = 1000L

/**
 * Show a site count for Home checks, delayed only for automatic checks.
 *
 * @param phase Home refresh state to update.
 * @param sites Number of distinct sites involved, including zero.
 * @param manual True to show progress immediately for a manual refresh.
 * @return Job to cancel if an automatic check ends early, or null for a
 *     manual refresh.
 */
internal fun CoroutineScope.showChecking(
    phase: MutableStateFlow<HomeRefreshState>,
    sites: Int,
    manual: Boolean
) = if (manual) {
    phase.value = HomeRefreshState.Checking(true, sites)
    null
} else {
    launch {
        delay(AUTO_PILL_MS)
        phase.value = HomeRefreshState.Checking(false, sites)
    }
}

private const val RESULT_PILL_MS = 2500L

/**
 * Show a refresh result briefly and clear only that result afterward.
 *
 * @param phase Home refresh state to update.
 * @param chapters Number of new chapters found, or zero if none.
 * @param failures Number of sites that failed, or zero if none.
 */
internal fun CoroutineScope.showResult(
    phase: MutableStateFlow<HomeRefreshState>,
    chapters: Int,
    failures: Int
) {
    val done = refreshResult(chapters, failures)
    phase.value = done
    val _ = launch {
        delay(RESULT_PILL_MS)
        val _ = phase.compareAndSet(done, HomeRefreshState.Idle)
    }
}

/**
 * Report new chapters ahead of failed sites in a refresh summary.
 *
 * @param chapters Number of new chapters found.
 * @param failures Number of sites that failed.
 * @return Found with its chapter count, Failed with its site count when
 *     no chapters are new, or UpToDate when both counts are zero.
 */
internal fun refreshResult(chapters: Int, failures: Int) = when {
    chapters > 0 -> HomeRefreshState.Finished(
        RefreshResult.Found,
        chapters
    )

    failures > 0 -> HomeRefreshState.Finished(
        RefreshResult.Failed,
        failures
    )

    else -> HomeRefreshState.Finished(RefreshResult.UpToDate)
}

/**
 * Count each source once across popular requests and due novel checks.
 *
 * @param plugins Sources selected for popular lists.
 * @param checkChapters Whether to include sources with novels due.
 * @param now Time in Unix milliseconds to find checks due.
 * @return Distinct site count, or zero when no site has work.
 */
internal fun NovelShelf.refreshSiteCount(
    plugins: List<InstalledPlugin>,
    checkChapters: Boolean,
    now: Long
): Int {
    val sites = plugins.mapTo(mutableSetOf()) { it.source }
    if (checkChapters) {
        val _ = due(now).mapTo(sites) { it.key.source }
    }
    return sites.size
}

/**
 * Count increases in unread chapter totals across saved novels.
 *
 * @param before Shelf before this refresh.
 * @return Sum of positive increases, or zero if no count grows.
 */
internal fun NovelShelf.chaptersAddedSince(before: NovelShelf): Int {
    val old = before.fresh.associate { it.key to it.newCount }
    return fresh.sumOf {
        (it.newCount - (old[it.key] ?: 0)).coerceAtLeast(0)
    }
}
