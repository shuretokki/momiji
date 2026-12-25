package io.github.shuretokki.sonnet.browse.health

import androidx.datastore.core.DataStore
import io.github.shuretokki.sonnet.plugin.ChallengeNeeded
import io.github.shuretokki.sonnet.plugin.ChapterContent
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.HostApprovalNeeded
import io.github.shuretokki.sonnet.plugin.InstalledPlugin
import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.PluginSource
import io.github.shuretokki.sonnet.plugin.PluginStore
import io.github.shuretokki.sonnet.plugin.SiteFailed
import io.github.shuretokki.sonnet.plugin.SourceBroken
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.plugin.Sources
import io.github.shuretokki.sonnet.plugin.recordHealth
import io.github.shuretokki.sonnet.reader.pictureAddress
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.jsoup.Jsoup

private const val MIN_CHAPTER_CHARS = 200

internal class PluginHealth(
    private val store: DataStore<PluginStore>,
    private val isConnected: () -> Boolean,
    private val probe: suspend (SourceKey, (HealthStep) -> Unit) ->
    HealthOutcome
) {
    private val lock = Mutex()

    suspend fun check(
        plugin: InstalledPlugin,
        onStep: (HealthStep) -> Unit
    ): Boolean = lock.withLock {
        val key = SourceKey(plugin.listUrl, plugin.id)
        if (!isConnected()) {
            false
        } else {
            if (installed(key)?.current == plugin.current) {
                runProbe(key, plugin, onStep)
            }
            isConnected()
        }
    }

    private suspend fun runProbe(
        key: SourceKey,
        plugin: InstalledPlugin,
        onStep: (HealthStep) -> Unit
    ) {
        var step = HealthStep.Code
        onStep(step)
        val outcome = try {
            probe(key) { next ->
                step = next
                onStep(next)
            }
        } catch (e: PluginException) {
            e.healthOutcome()
        } catch (_: IOException) {
            HealthOutcome.Unavailable
        }
        if (isConnected()) store.recordHealth(plugin, outcome, step)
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
        if (p != null && next != null && isConnected()) {
            store.recordHealth(p, next, step, fromUse = true)
        }
        return res
    }

    private suspend fun installed(key: SourceKey) =
        store.data.first().installed.find {
            it.listUrl == key.listUrl && it.id == key.id
        }
}

internal suspend fun Sources.probeHealth(
    key: SourceKey,
    at: (HealthStep) -> Unit,
    decodesCover: suspend (SourcePicture) -> Boolean
) = use(key) { src ->
    at(HealthStep.Popular)
    val link = src.popular(page = 1, latest = false)
        .firstOrNull { it.name.isNotBlank() && it.path.isNotBlank() }
        ?: throw SourceBroken("No novels")
    at(HealthStep.Novel)
    val novel = src.novel(link.path)
    val path = src.firstChapterPath(novel, link.path)
    at(HealthStep.Chapter)
    if (!src.chapter(path).hasSample()) {
        throw SourceBroken("Chapter has no readable sample")
    }
    at(HealthStep.Cover)
    val url = novel.cover ?: link.cover
    if (url != null && decodesCover(SourcePicture(url, key))) {
        HealthOutcome.Working
    } else {
        HealthOutcome.MissingCover
    }
}

private suspend fun PluginSource.firstChapterPath(
    novel: SourceNovel,
    novelPath: String
): String {
    if (novel.name.isBlank()) throw SourceBroken("No title")
    val path = novel.chapters.firstOrNull { it.path.isNotBlank() }?.path
    val next = if (path == null && (novel.totalPages ?: 1) > 1) {
        chapters(novelPath, "2")
            .firstOrNull { it.path.isNotBlank() }?.path
    } else {
        null
    }
    return path ?: next ?: throw SourceBroken("No chapters")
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
