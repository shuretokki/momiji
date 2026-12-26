package io.github.shuretokki.sonnet.sourceui

import androidx.annotation.StringRes
import io.github.shuretokki.sonnet.R
import io.github.shuretokki.sonnet.plugin.PluginStore

/** Setup that must happen before a page can show novels. */
internal enum class FirstStep(
    @StringRes val note: Int,
    @StringRes val action: Int
) {
    AddList(R.string.first_list_note, R.string.plugins_add_list),
    Install(R.string.first_plugin_note, R.string.first_plugin)
}

/** Find what a person has to do next, or null once a plugin is there. */
internal fun PluginStore.firstStep() = when {
    installed.isNotEmpty() -> null
    lists.isEmpty() -> FirstStep.AddList
    else -> FirstStep.Install
}
