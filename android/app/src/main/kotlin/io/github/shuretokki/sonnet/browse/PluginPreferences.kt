package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.PluginLibrary
import io.github.shuretokki.sonnet.plugin.PluginSetting
import io.github.shuretokki.sonnet.plugin.SettingValue
import io.github.shuretokki.sonnet.plugin.Sources
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.verify.forgetAccount
import java.io.IOException

/**
 * Read and save what a person sets for one plugin.
 *
 * @param sources Provides a loaded plugin for each settings query.
 * @param library Saves details, setting choices and sign-in state.
 */
internal class PluginPreferences(
    private val sources: Sources,
    private val library: PluginLibrary
) {
    /**
     * Ask a plugin for its settings.
     *
     * Also saves any available details for this installed revision.
     *
     * @param plugin Installed plugin whose settings to load.
     * @return Declared settings, empty if absent or loading fails.
     */
    suspend fun load(plugin: InstalledPlugin): PluginSettings = try {
        val key = plugin.source
        val defs = sources.use(key) { src ->
            val next = src.details()
            val _ = library.edit(key) {
                it.withDetails(plugin, next)
            }
            src.settings()
        }
        PluginSettings(defs)
    } catch (_: PluginException) {
        PluginSettings()
    } catch (_: IOException) {
        PluginSettings()
    }

    /**
     * Save a setting for a plugin without replacing other settings.
     *
     * @param plugin Installed plugin whose preference changes.
     * @param key Storage key declared by this plugin.
     * @param value Text or boolean choice to save under that key.
     */
    suspend fun save(
        plugin: InstalledPlugin,
        key: String,
        value: SettingValue
    ) {
        val _ = library.edit(plugin.source) {
            it.copy(settings = it.settings + (key to value))
        }
    }

    /**
     * Let a plugin use what a person signed in to.
     *
     * @param plugin Installed plugin allowed to use this sign-in.
     */
    suspend fun signIn(plugin: InstalledPlugin) = use(plugin, true)

    /**
     * Revoke a plugin's sign-in and clear data in its account profile.
     *
     * @param plugin Installed plugin whose sign-in to remove.
     */
    suspend fun signOut(plugin: InstalledPlugin) {
        use(plugin, false)
        forgetAccount(plugin.source.profile)
    }

    private suspend fun use(plugin: InstalledPlugin, account: Boolean) {
        val _ = library.edit(plugin.source) { it.signedIn(account) }
    }
}

/**
 * Change account access without changing other host permissions.
 *
 * @param on Whether this plugin may use a saved sign-in.
 * @return Plugin copy with this account access choice.
 */
internal fun InstalledPlugin.signedIn(on: Boolean) =
    copy(hosts = hosts.copy(signedIn = on))

/**
 * Group settings by their declared storage keys.
 *
 * @property entries Source defaults by key, empty when none are
 *     available.
 */
internal data class PluginSettings(
    val entries: Map<String, PluginSetting> = emptyMap()
)

/**
 * Keep a person's overrides separate from declared defaults.
 *
 * @property values Saved overrides by key, empty when none exist.
 */
internal data class SavedSettings(val values: Map<String, SettingValue>)
