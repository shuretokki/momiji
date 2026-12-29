package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.OWN_FILES
import io.github.shuretokki.momiji.plugin.PluginLibrary
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.isHttps
import io.github.shuretokki.momiji.plugin.source
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable

@Serializable
internal data class BackupPlugins(
    val lists: List<String> = emptyList(),
    val installed: List<SourceKey> = emptyList()
) {
    /**
     * Copy portable plugin metadata and discard duplicate entries.
     *
     * @param store Saved list addresses and plugin installations.
     */
    constructor(store: PluginStore) : this(
        store.lists.distinct(),
        store.installed.map(InstalledPlugin::source).distinct()
    )

    /**
     * Check plugin identities for use in a library backup.
     *
     * @return True if each address uses HTTPS without credentials and
     *     each plugin pairs a nonblank ID with an address or a file
     *     marker.
     */
    fun isValid() = lists.all(::isHttps) && installed.all {
        it.id.isNotBlank() &&
            (it.listUrl == OWN_FILES || isHttps(it.listUrl))
    }

    /**
     * Find missing plugins and lists needed for installation.
     *
     * @param store Saved lists and plugins on this device.
     * @return Lists to add, remote plugins to install, and plugins to
     *     reinstall from files.
     */
    fun planRestore(store: PluginStore): PluginRestorePlan {
        val kept = store.installed.mapTo(
            hashSetOf(),
            InstalledPlugin::source
        )
        val keys = installed.toSet() - kept
        val (files, remote) = keys.partition {
            it.listUrl == OWN_FILES
        }
        val urls = (lists + remote.map { it.listUrl }).toSet()
        return PluginRestorePlan(
            urls - store.lists.toSet(),
            remote,
            files
        )
    }
}

internal data class PluginRestorePlan(
    val lists: Set<String>,
    val remote: List<SourceKey>,
    val files: List<SourceKey>
)

internal data class PluginRestoreFailures(
    val lists: List<String> = emptyList(),
    val plugins: List<SourceKey> = emptyList()
) {
    val hasFailures get() = lists.isNotEmpty() || plugins.isNotEmpty()
}

/**
 * Restore list addresses and remote plugins from a confirmed preview.
 *
 * Skip lists and plugins already present on this device.
 *
 * @param plan Confirmed preview with file plugins for manual reinstall.
 * @return Failed list addresses and plugin identities. Both lists are
 *     empty if no restoration fails.
 */
internal suspend fun PluginLibrary.restoreBackup(
    plan: PluginRestorePlan
): PluginRestoreFailures {
    val store = attemptPluginRestore { snapshots.first() }
        ?: return PluginRestoreFailures(
            plan.lists.toList(),
            plan.remote
        )
    val urls = plan.lists - store.lists.toSet()
    val kept = store.installed.mapTo(
        hashSetOf(),
        InstalledPlugin::source
    )
    val byUrl = plan.remote.filterNot { it in kept }
        .groupBy { it.listUrl }
    val failedLists = mutableListOf<String>()
    val failedPlugins = mutableListOf<SourceKey>()
    for (url in urls + byUrl.keys) {
        val keys = byUrl[url].orEmpty()
        val errs = restoreList(url, url in urls, keys)
        failedLists += errs.lists
        failedPlugins += errs.plugins
    }
    return PluginRestoreFailures(failedLists, failedPlugins)
}

private suspend fun PluginLibrary.restoreList(
    url: String,
    add: Boolean,
    keys: List<SourceKey>
): PluginRestoreFailures {
    val byId = attemptPluginRestore {
        val list = loadList(url)
        if (add) {
            val _ = addList(url)
        }
        list.associateBy { it.id }
    } ?: return PluginRestoreFailures(
        if (add) listOf(url) else emptyList(),
        keys
    )
    val errs = keys.filter { key ->
        val entry = byId[key.id]
        val added = entry?.let {
            attemptPluginRestore { install(url, it) }
        }
        added == null &&
            attemptPluginRestore { snapshots.first().find(key) } == null
    }
    return PluginRestoreFailures(plugins = errs)
}

private suspend fun <T> attemptPluginRestore(
    work: suspend () -> T
): T? = try {
    work()
} catch (err: CancellationException) {
    throw err
} catch (_: IOException) {
    null
} catch (_: IllegalArgumentException) {
    null
} catch (_: IllegalStateException) {
    null
} catch (_: SecurityException) {
    null
}
