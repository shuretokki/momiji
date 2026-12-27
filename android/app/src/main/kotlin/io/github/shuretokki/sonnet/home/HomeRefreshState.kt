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

internal fun NovelShelf.chaptersAddedSince(before: NovelShelf): Int {
    val old = before.fresh.associate { it.key to it.newCount }
    return fresh.sumOf {
        (it.newCount - (old[it.key] ?: 0)).coerceAtLeast(0)
    }
}
