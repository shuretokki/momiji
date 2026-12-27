package io.github.shuretokki.sonnet.plugin

import androidx.datastore.core.DataStore
import kotlinx.serialization.Serializable

/**
 * Keep step outcomes tied to one installed plugin revision.
 *
 * @property revision Installed revision when these outcomes were
 *     recorded.
 * @property checkedAtMs Time of this check in epoch milliseconds.
 * @property results Outcomes by step, empty if none were recorded.
 */
@Serializable
data class PluginCheck(
    val revision: Revision,
    val checkedAtMs: Long,
    val results: Map<HealthStep, HealthOutcome> = emptyMap()
) {
    /**
     * Summarize which failures prevent finding or reading a novel.
     *
     * Failure in all recorded listing steps or any reading step
     * fails this check. Otherwise an outcome other than working warns.
     * Empty results count as working here.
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

/**
 * Replace a plugin's saved health with a complete check.
 *
 * Saves results only if this plugin and its revision still match.
 *
 * @param plugin Installed plugin snapshot used for this check.
 * @param results Outcomes by step to save with a fresh timestamp.
 */
internal suspend fun DataStore<PluginStore>.recordCheck(
    plugin: InstalledPlugin,
    results: Map<HealthStep, HealthOutcome>
) = editCheck(plugin) {
    PluginCheck(plugin.current, System.currentTimeMillis(), results)
}

/**
 * Update one step after ordinary use, and leave other steps alone.
 *
 * Saves only for a matching revision. Keeps any existing timestamp.
 *
 * @param plugin Installed plugin snapshot used for this operation.
 * @param step Check step that corresponds to this operation.
 * @param outcome New outcome to save for this step.
 */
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
