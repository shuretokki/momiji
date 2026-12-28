package io.github.shuretokki.momiji.plugin

import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Find installed plugins that have another version in their list.
 *
 * @param library Loads and tracks downloaded lists.
 * @param store Supplies installations and registered list addresses.
 * @param nowMs Clock in milliseconds for measuring refresh intervals.
 */
internal class PluginUpdates(
    private val library: PluginLibrary,
    private val store: Flow<PluginStore>,
    private val nowMs: () -> Long
) {
    private val lock = Mutex()
    private val askedAtMs = mutableMapOf<String, Long>()
    val updates = combine(store, library.lists) { db, lists ->
        db.installed.filter { p ->
            val list = lists[p.listUrl].takeIf { p.listUrl in db.lists }
            p.hasUpdate(list?.find { it.id == p.id })
        }
    }

    /**
     * Refresh lists for installed plugins that came from a list.
     *
     * Wait at least [REFRESH_INTERVAL_MS] between attempts per list.
     * After a failed request, keep prior entries.
     */
    suspend fun refresh() = lock.withLock {
        val db = store.first()
        val used = db.installed.map { it.listUrl }.toSet() - OWN_FILES
        for (url in db.lists.filter { it in used && isDue(it) }) {
            try {
                val _ = library.loadList(url)
            } catch (_: IOException) {
                // keep what this list said before.
            } catch (_: IllegalArgumentException) {
                // keep what this list said before.
            }
            askedAtMs[url] = nowMs()
        }
    }

    private fun isDue(url: String): Boolean {
        val last = askedAtMs[url]
        return last == null || nowMs() - last >= REFRESH_INTERVAL_MS
    }
}

/**
 * Compare an installed version with a listed version.
 *
 * @param latest Current list entry, or null when none is available.
 * @return True for any different version, regardless of its order.
 */
internal fun InstalledPlugin.hasUpdate(latest: ListedPlugin?) =
    latest != null && latest.version != current.version

private const val REFRESH_INTERVAL_MS = 21_600_000L
