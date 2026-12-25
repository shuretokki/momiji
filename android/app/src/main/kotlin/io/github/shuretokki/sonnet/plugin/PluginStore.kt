package io.github.shuretokki.sonnet.plugin

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import io.github.shuretokki.sonnet.storage.JsonSerializer
import kotlinx.serialization.Serializable

@Serializable
data class PluginStore(
    val lists: List<String> = emptyList(),
    val installed: List<InstalledPlugin> = emptyList()
)

@Serializable
data class InstalledPlugin(
    val id: String,
    val name: String,
    val site: String,
    val lang: String,
    val iconUrl: String,
    val listUrl: String,
    val current: Revision,
    val previous: Revision? = null,
    val hosts: HostRules,
    val lastCheck: PluginCheck? = null,
    val settings: Map<String, SettingValue> = emptyMap()
) {
    val health get() = lastCheck?.takeIf {
        it.revision == current && it.results.isNotEmpty()
    }
}

@Serializable
data class Revision(val version: String, val sha256: String)

internal val pluginSerializer = JsonSerializer(
    PluginStore(),
    PluginStore.serializer(),
    "plugin store"
)

val Context.pluginStore by dataStore(
    fileName = "plugins.json",
    serializer = pluginSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler { PluginStore() }
)
