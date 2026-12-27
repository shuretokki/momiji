package io.github.shuretokki.sonnet.browse.health

import androidx.datastore.core.DataStore
import io.github.shuretokki.sonnet.content.pictureAddress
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jsoup.Jsoup

internal class PluginHealth(
    private val store: DataStore<PluginStore>,
    private val isConnected: () -> Boolean,
    private val probe: suspend (SourceKey, HealthRun) -> Unit
) {
    private val lock = Mutex()

    /**
     * Probe one installed revision and record its results while online.
     *
     * If this revision is absent or this device is offline at startup,
     * skip this check.
     *
     * @param plugin Installed plugin and revision to check.
     * @param onStep Receives a step when that step is about to run.
     * @return Whether connectivity is available when this call ends.
     */
    suspend fun check(
        plugin: InstalledPlugin,
        onStep: (HealthStep) -> Unit
    ): Boolean = lock.withLock {
        val key = plugin.source
        if (!isConnected()) return@withLock false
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
                store.recordCheck(plugin, run.results)
            }
        }
        isConnected()
    }

    /**
     * Record a changed check outcome from an ordinary source load.
     *
     * Saves an outcome only while online and for a matching revision.
     *
     * @param key Source whose health can change.
     * @param step Check step that corresponds to this load.
     * @param fetch Operation to run even when health cannot be saved.
     * @param outcome Classifies a result. Returns null to skip saving.
     * @return Original load result.
     */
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
        store.data.first().find(key)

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

private const val MIN_CHAPTER_CHARS = 200

/**
 * Check whether a chapter has content usable as a health sample.
 *
 * @return True for at least one picture address, enough visible
 *     text, or an HTML image with a usable address.
 */
internal fun ChapterContent.hasSample() = when (this) {
    is ChapterContent.Pictures -> urls.any(String::isNotBlank)

    is ChapterContent.Text -> Jsoup.parse(html).let { doc ->
        doc.text().length >= MIN_CHAPTER_CHARS ||
            doc.select("img").any { it.pictureAddress().isNotEmpty() }
    }
}

/**
 * Classify a failed source call for display in a health check.
 *
 * @return Verification, blocked access, permission, unavailable site
 *     or broken plugin, based on this failure.
 */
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
