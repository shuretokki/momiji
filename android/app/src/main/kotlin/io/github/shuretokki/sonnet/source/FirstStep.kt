package io.github.shuretokki.sonnet.source

import androidx.annotation.StringRes
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.plugin.PluginStore

/**
 * Find what a person must do before browsing plugin content.
 *
 * @return Add a list if none exists, or install a plugin if a list
 *     exists. Null when at least one plugin is installed.
 */
internal fun PluginStore.firstStep() = when {
    installed.isNotEmpty() -> null
    lists.isEmpty() -> FirstStep.AddList
    else -> FirstStep.Install
}

/** Setup that must happen before a page can show novels. */
internal enum class FirstStep(
    @StringRes val note: Int,
    @StringRes val action: Int
) {
    AddList(R.string.first_list_note, R.string.plugins_add_list),
    Install(R.string.first_plugin_note, R.string.first_plugin)
}
