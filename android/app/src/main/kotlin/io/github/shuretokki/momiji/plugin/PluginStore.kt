package io.github.shuretokki.momiji.plugin

import android.content.Context
import io.github.shuretokki.momiji.storage.JsonSerializer
import io.github.shuretokki.momiji.storage.recoveringDataStore
import kotlinx.serialization.Serializable

@Serializable
data class PluginStore(
    val lists: List<String> = emptyList(),
    val installed: List<InstalledPlugin> = emptyList()
) {
    /**
     * Look up an installation by both list address and plugin ID.
     *
     * @param key Identity of an installed source.
     * @return Matching plugin, or null if no installation matches.
     */
    fun find(key: SourceKey) = installed.find { it.source == key }
}

@Serializable
data class PluginDetails(
    val hasAccounts: Boolean? = null,
    val openingMarksRead: Boolean? = null,
    val kind: TitleKind? = null
)

@Serializable
data class InstalledPlugin(
    val id: String,
    val name: String,
    val site: PluginSite,
    val lang: String,
    val iconUrl: String,
    val listUrl: String,
    val current: Revision,
    val previous: Revision? = null,
    val hosts: HostRules,
    val lastCheck: PluginCheck? = null,
    val settings: Map<String, SettingValue> = emptyMap(),
    val details: PluginDetails? = null
) {
    val health get() = lastCheck?.takeIf {
        it.revision == current && it.results.isNotEmpty()
    }

    internal val allowsChapterPrefetch get() =
        !hosts.signedIn || details?.openingMarksRead == false

    /**
     * Change revisions and clear health and details for prior code.
     *
     * @param revision Version and hash to make current.
     * @param previous Revision to roll back to, or null if unavailable.
     * @return Plugin copy with these revisions and cleared metadata.
     */
    internal fun withRevision(revision: Revision, previous: Revision?) =
        copy(
            current = revision,
            previous = previous,
            lastCheck = null,
            details = null
        )

    /**
     * Accept details only for this installed source and revision.
     *
     * @param plugin Plugin snapshot used when reading details.
     * @param details Source details, or null to clear saved details.
     * @return Plugin with these details, or this plugin when unchanged
     *     or when this snapshot no longer matches.
     */
    internal fun withDetails(
        plugin: InstalledPlugin,
        details: PluginDetails?
    ) = if (source == plugin.source && current == plugin.current &&
        this.details != details
    ) {
        copy(details = details)
    } else {
        this
    }
}

@Serializable
data class Revision(val version: String, val sha256: String)

internal val pluginSerializer = JsonSerializer(
    PluginStore(),
    PluginStore.serializer(),
    "plugin store"
)

val Context.pluginStore by recoveringDataStore(
    "plugins.json",
    pluginSerializer
)
