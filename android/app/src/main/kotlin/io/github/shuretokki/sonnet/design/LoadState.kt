package io.github.shuretokki.sonnet.design

import io.github.shuretokki.sonnet.plugin.PluginException

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>

    data class Ready<T>(val value: T) : LoadState<T>

    data class Failed(val error: PluginException) : LoadState<Nothing>
}
