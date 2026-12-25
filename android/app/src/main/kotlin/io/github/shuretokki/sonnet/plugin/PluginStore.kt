package io.github.shuretokki.sonnet.plugin

import android.content.Context
import androidx.datastore.core.DataStore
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
    val health get() = lastCheck?.takeIf { it.revision == current }
}

@Serializable
data class PluginCheck(
    val revision: Revision,
    val outcome: HealthOutcome,
    val step: HealthStep?,
    val checkedAtMs: Long
)

@Serializable
enum class HealthOutcome {
    Working,
    MissingCover,
    Verification,
    Blocked,
    Permission,
    Unavailable,
    Broken
}

@Serializable
enum class HealthStep { Code, Popular, Novel, Chapter, Cover }

internal suspend fun DataStore<PluginStore>.recordHealth(
    plugin: InstalledPlugin,
    outcome: HealthOutcome,
    step: HealthStep? = null,
    fromUse: Boolean = false
) {
    val check = PluginCheck(
        plugin.current,
        outcome,
        step,
        System.currentTimeMillis()
    )
    val _ = updateData { store ->
        store.copy(
            installed = store.installed.map {
                val old = it.health?.outcome
                val later = it.health?.step.isAfter(step)
                val other = it.id != plugin.id ||
                    it.listUrl != plugin.listUrl ||
                    it.current != plugin.current
                val known = old == outcome ||
                    (
                        old == HealthOutcome.MissingCover &&
                            outcome == HealthOutcome.Working
                        )
                val keeps = known || later
                if (other || (fromUse && keeps)) {
                    it
                } else {
                    it.copy(lastCheck = check)
                }
            }
        )
    }
}

// a good load says nothing about steps that come after it.
private fun HealthStep?.isAfter(step: HealthStep?) =
    this != null && step != null && this > step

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
