package io.github.shuretokki.momiji.source

import io.github.shuretokki.momiji.plugin.PluginException
import io.github.shuretokki.momiji.plugin.SourceBroken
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
 * Run a plugin request and report its result as a screen load state.
 *
 * @param block Request that supplies a result for this screen.
 * @return Ready with its value, or Failed for a plugin or I/O error.
 *     An I/O error counts as a broken source.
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

/**
 * Start a scope for screen work on Android's main thread.
 *
 * @return New scope whose child failures leave sibling jobs active.
 */
internal fun screenScope() =
    CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
