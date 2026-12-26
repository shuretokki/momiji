package io.github.shuretokki.sonnet.sourceui

import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.SourceBroken
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>

    data class Ready<T>(val value: T) : LoadState<T>

    data class Failed(val error: PluginException) : LoadState<Nothing>
}

/**
 * Run one plugin request.
 *
 * @param block Request that may fail with a [PluginException].
 * @return Ready with its value, or Failed. Unreadable plugin code counts
 *   as a broken source.
 */
internal suspend fun <T> loadState(
    block: suspend () -> T
): LoadState<T> = try {
    LoadState.Ready(block())
} catch (e: PluginException) {
    LoadState.Failed(e)
} catch (e: IOException) {
    LoadState.Failed(SourceBroken("Plugin code is unreadable", e))
}

internal fun screenScope() =
    CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
