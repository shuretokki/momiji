package io.github.shuretokki.sonnet.plugin

import androidx.datastore.core.DataStore
import kotlinx.serialization.Serializable

@Serializable
enum class HealthOutcome {
    Working,
    Verification,
    Blocked,
    Permission,
    Unavailable,
    Broken,
    Skipped
}

@Serializable
enum class HealthStep {
    Code,
    Popular,
    Latest,
    Search,
    Novel,
    Chapter,
    Cover
}

enum class HealthState { Working, Warning, Failed }

private val listSteps =
    setOf(HealthStep.Popular, HealthStep.Latest, HealthStep.Search)
private val readingSteps =
    setOf(HealthStep.Code, HealthStep.Novel, HealthStep.Chapter)

private val failures = setOf(
    HealthOutcome.Blocked,
    HealthOutcome.Unavailable,
    HealthOutcome.Broken
)

/** Results of one plugin version, step by step. */
@Serializable
data class PluginCheck(
    val revision: Revision,
    val checkedAtMs: Long,
    val results: Map<HealthStep, HealthOutcome> = emptyMap()
) {
    /**
     * Failed means that a person cannot find or read any novel. A step
     * that waits for a person, such as a site check, only warns.
     */
    val state: HealthState
        get() {
            val broken = results.filterValues { it in failures }.keys
            val lists = results.keys.intersect(listSteps)
            val unlisted =
                lists.isNotEmpty() && broken.containsAll(lists)
            return when {
                results.values.all { it == HealthOutcome.Working } ->
                    HealthState.Working

                unlisted || broken.any { it in readingSteps } ->
                    HealthState.Failed

                else -> HealthState.Warning
            }
        }
}

internal suspend fun DataStore<PluginStore>.recordCheck(
    plugin: InstalledPlugin,
    results: Map<HealthStep, HealthOutcome>
) = editCheck(plugin) {
    PluginCheck(plugin.current, System.currentTimeMillis(), results)
}

/** Update one step after ordinary use, and leave other steps alone. */
internal suspend fun DataStore<PluginStore>.recordUse(
    plugin: InstalledPlugin,
    step: HealthStep,
    outcome: HealthOutcome
) = editCheck(plugin) { old ->
    val base =
        old ?: PluginCheck(plugin.current, System.currentTimeMillis())
    base.copy(results = base.results + (step to outcome))
}

private suspend fun DataStore<PluginStore>.editCheck(
    plugin: InstalledPlugin,
    change: (PluginCheck?) -> PluginCheck
) {
    val _ = updateData { store ->
        store.copy(
            installed = store.installed.map {
                val same = it.id == plugin.id &&
                    it.listUrl == plugin.listUrl &&
                    it.current == plugin.current
                if (same) it.copy(lastCheck = change(it.health)) else it
            }
        )
    }
}
