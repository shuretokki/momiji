package io.github.shuretokki.sonnet.browse.health

import io.github.shuretokki.sonnet.plugin.ChapterPath
import io.github.shuretokki.sonnet.plugin.HealthOutcome
import io.github.shuretokki.sonnet.plugin.HealthStep
import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.NovelPath
import io.github.shuretokki.sonnet.plugin.PluginDetails
import io.github.shuretokki.sonnet.plugin.PluginException
import io.github.shuretokki.sonnet.plugin.PluginSource
import io.github.shuretokki.sonnet.plugin.SourceBroken
import io.github.shuretokki.sonnet.plugin.SourceKey
import io.github.shuretokki.sonnet.plugin.SourceNovel
import io.github.shuretokki.sonnet.plugin.SourcePicture
import io.github.shuretokki.sonnet.plugin.Sources
import io.github.shuretokki.sonnet.plugin.picture
import java.io.IOException

/**
 * Record each check step, and continue after a step fails.
 *
 * @param canProbeChapter Report whether this check may open a chapter.
 * @param saveDetails Store details before checking chapter access.
 * @param onStep Receive each step before it runs.
 */
internal class HealthRun(
    private val canProbeChapter: suspend () -> Boolean = { true },
    val saveDetails: suspend (PluginDetails?) -> Unit = {},
    private val onStep: (HealthStep) -> Unit
) {
    private val seen = mutableMapOf<HealthStep, HealthOutcome>()

    /** Every step in order. Steps that never ran count as skipped. */
    val results get() = HealthStep.entries.associateWith {
        seen[it] ?: HealthOutcome.Skipped
    }

    /**
     * Run one step and record its outcome.
     *
     * @param step Step to report.
     * @param block Request that this step makes.
     * @return Its value, or null when it failed or was skipped.
     */
    suspend fun <T : Any> step(
        step: HealthStep,
        block: suspend () -> T
    ): T? {
        if (step == HealthStep.Chapter &&
            !canProbeChapter()
        ) {
            return null
        }
        onStep(step)
        return try {
            block().also { seen[step] = HealthOutcome.Working }
        } catch (e: PluginException) {
            seen[step] = e.healthOutcome()
            null
        } catch (_: IOException) {
            seen[step] = HealthOutcome.Unavailable
            null
        }
    }
}

/** Find a novel in one source, then read it. */
internal class HealthProbe(
    private val sources: Sources,
    private val key: SourceKey,
    private val run: HealthRun,
    private val decodesCover: suspend (SourcePicture) -> Boolean
) {
    suspend fun start() {
        val opens = ask(HealthStep.Code) {
            run.saveDetails(it.details())
        } != null
        if (opens) findNovel()?.let { read(it) }
    }

    private suspend fun findNovel(): NovelLink? {
        val popular = ask(HealthStep.Popular) {
            it.popular(page = 1, latest = false).sample()
        }
        val latest = ask(HealthStep.Latest) {
            it.popular(page = 1, latest = true).sample()
        }
        val listed = popular ?: latest
        val found = ask(HealthStep.Search) {
            it.search(searchTerm(listed), page = 1).sample()
        }
        return listed ?: found
    }

    private suspend fun read(link: NovelLink) {
        val novel =
            ask(HealthStep.Novel) { it.titledNovel(link.path) }
        novel?.let { n ->
            val _ = ask(HealthStep.Chapter) {
                it.readFirst(n, link.path)
            }
        }
        val pic = (novel?.cover ?: link.cover).picture(key)
        if (novel == null && pic == null) return
        val _ = run.step(HealthStep.Cover) {
            val shown = pic?.let { decodesCover(it) }
            checkCover(shown == true)
        }
    }

    private suspend fun <T : Any> ask(
        step: HealthStep,
        block: suspend (PluginSource) -> T
    ) = run.step(step) { sources.use(key, block) }
}

private fun List<NovelLink>.sample(): NovelLink =
    firstOrNull { it.name.isNotBlank() && it.path.text.isNotBlank() }
        ?: throw SourceBroken("No novels")

private const val COMMON_WORD = "the"

// a word from a listed title should find at least that novel.
internal fun searchTerm(link: NovelLink?): String =
    link?.name?.split(' ')?.maxByOrNull(String::length) ?: COMMON_WORD

private suspend fun PluginSource.titledNovel(path: NovelPath) =
    novel(path).also {
        if (it.name.isBlank()) throw SourceBroken("No title")
    }

private suspend fun PluginSource.readFirst(
    novel: SourceNovel,
    novelPath: NovelPath
) {
    val path = firstChapterPath(novel, novelPath)
    if (!chapter(path).hasSample()) {
        throw SourceBroken("Chapter has no readable sample")
    }
}

private suspend fun PluginSource.firstChapterPath(
    novel: SourceNovel,
    novelPath: NovelPath
): ChapterPath {
    val path = novel.chapters.firstOrNull {
        it.path.text.isNotBlank()
    }?.path
    val next = if (path == null && (novel.totalPages ?: 1) > 1) {
        chapters(novelPath, "2")
            .firstOrNull { it.path.text.isNotBlank() }?.path
    } else {
        null
    }
    return path ?: next ?: throw SourceBroken("No chapters")
}

private fun checkCover(shown: Boolean) {
    if (!shown) throw SourceBroken("No cover")
}
