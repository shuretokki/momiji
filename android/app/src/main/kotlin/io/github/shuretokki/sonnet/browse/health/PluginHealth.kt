package io.github.shuretokki.sonnet.browse.health

import androidx.datastore.core.DataStore
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.ChapterContent
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginDetails
import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.recordCheck
import io.github.shuretokki.sonnet.plugin.recordUse
import io.github.shuretokki.sonnet.plugin.source
import io.github.shuretokki.sonnet.reader.pictureAddress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jsoup.Jsoup

private const val MIN_CHAPTER_CHARS = 200

internal class PluginHealth(
    private val store: DataStore<PluginStore>,
    private val isConnected: () -> Boolean,
    private val probe: suspend (SourceKey, HealthRun) -> Unit
) {
    private val lock = Mutex()

    suspend fun check(
        plugin: InstalledPlugin,
        onStep: (HealthStep) -> Unit
    ): Boolean = lock.withLock {
        val key = plugin.source
        if (!isConnected()) {
            false
        } else {
            if (installed(key)?.current == plugin.current) {
                val run = HealthRun(
                    canProbeChapter = {
                        installed(key)?.takeIf {
                            it.current == plugin.current
                        }?.allowsChapterPrefetch == true
                    },
                    saveDetails = { saveDetails(plugin, it) },
                    onStep = onStep
                )
                probe(key, run)
                if (isConnected()) {
                    store.recordCheck(
                        plugin,
                        run.results
                    )
                }
            }
            isConnected()
        }
    }

    suspend fun <T> observeLoad(
        key: SourceKey,
        step: HealthStep,
        fetch: suspend () -> T,
        outcome: (T) -> HealthOutcome?
    ): T {
        val p = installed(key)
        val res = fetch()
        val next = outcome(res)
        val changed =
            next != null && p?.health?.results?.get(step) != next
        if (p != null && changed && isConnected()) {
            store.recordUse(p, step, next)
        }
        return res
    }

    private suspend fun installed(key: SourceKey) =
        store.data.first().installed.find {
            it.listUrl == key.listUrl && it.id == key.id
        }

    private suspend fun saveDetails(
        plugin: InstalledPlugin,
        details: PluginDetails?
    ) {
        val _ = store.updateData { old ->
            val next = old.installed.map {
                it.withDetails(plugin, details)
            }
            old.copy(installed = next)
        }
    }
}

internal fun ChapterContent.hasSample() = when (this) {
    is ChapterContent.Pictures -> urls.any(String::isNotBlank)

    is ChapterContent.Text -> Jsoup.parse(html).let { doc ->
        doc.text().length >= MIN_CHAPTER_CHARS ||
            doc.select("img").any { it.pictureAddress().isNotEmpty() }
    }
}

internal fun PluginException.healthOutcome() = when (this) {
    is ChallengeNeeded -> if (refused) {
        HealthOutcome.Blocked
    } else {
        HealthOutcome.Verification
    }

    is HostApprovalNeeded -> HealthOutcome.Permission

    is SiteFailed -> HealthOutcome.Unavailable

    else -> HealthOutcome.Broken
}
