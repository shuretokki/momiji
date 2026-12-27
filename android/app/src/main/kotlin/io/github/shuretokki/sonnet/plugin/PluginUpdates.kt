package io.github.shuretokki.sonnet.plugin

import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Find installed plugins that have another version in their list. */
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

    /** Ask each used list for versions, at most once in six hours. */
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

internal fun InstalledPlugin.hasUpdate(latest: ListedPlugin?) =
    latest != null && latest.version != current.version

private const val REFRESH_INTERVAL_MS = 21_600_000L
