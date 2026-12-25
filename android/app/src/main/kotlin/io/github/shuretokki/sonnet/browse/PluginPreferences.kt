package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.PluginLibrary
import io.github.shuretokki.sonnet.plugin.PluginSetting
import io.github.shuretokki.sonnet.plugin.SettingValue
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.Sources
import java.io.IOException

/** Settings that a plugin declares, by their storage key. */
internal data class PluginSettings(
    val entries: Map<String, PluginSetting> = emptyMap()
)

/** Values that a person changed, by their storage key. */
internal data class SavedSettings(val values: Map<String, SettingValue>)

/** Read and save what a person sets for one plugin. */
internal class PluginPreferences(
    private val sources: Sources,
    private val library: PluginLibrary
) {
    /**
     * Ask a plugin for its settings.
     *
     * @param plugin Installed plugin.
     * @return Its settings. Empty when it has none or cannot start.
     */
    suspend fun load(plugin: InstalledPlugin): PluginSettings = try {
        PluginSettings(sources.use(plugin.key()) { it.settings() })
    } catch (_: PluginException) {
        PluginSettings()
    } catch (_: IOException) {
        PluginSettings()
    }

    suspend fun save(
        plugin: InstalledPlugin,
        key: String,
        value: SettingValue
    ) {
        val _ = library.edit(plugin.key()) {
            it.copy(settings = it.settings + (key to value))
        }
    }
}

private fun InstalledPlugin.key() = SourceKey(listUrl, id)
