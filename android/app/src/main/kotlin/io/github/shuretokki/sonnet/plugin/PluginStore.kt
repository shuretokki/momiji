package io.github.shuretokki.sonnet.plugin

import android.content.Context
import io.github.shuretokki.sonnet.storage.JsonSerializer
import io.github.shuretokki.sonnet.storage.recoveringDataStore
import kotlinx.serialization.Serializable

@Serializable
data class PluginStore(
    val lists: List<String> = emptyList(),
    val installed: List<InstalledPlugin> = emptyList()
) {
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

    internal fun withRevision(revision: Revision, previous: Revision?) =
        copy(
            current = revision,
            previous = previous,
            lastCheck = null,
            details = null
        )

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
