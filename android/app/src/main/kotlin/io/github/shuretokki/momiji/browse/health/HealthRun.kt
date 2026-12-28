package io.github.shuretokki.momiji.browse.health

import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.HealthOutcome
import io.github.shuretokki.momiji.plugin.HealthStep
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.PluginDetails
import io.github.shuretokki.momiji.plugin.PluginException
import io.github.shuretokki.momiji.plugin.PluginSource
import io.github.shuretokki.momiji.plugin.SourceBroken
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourceNovel
import io.github.shuretokki.momiji.plugin.SourcePicture
import io.github.shuretokki.momiji.plugin.Sources
import io.github.shuretokki.momiji.plugin.picture
import java.io.IOException

/**
 * Record each check step, and continue after a step fails.
 *
 * @param canProbeChapter Report whether this check may open a chapter.
 * @property saveDetails Store details before checking chapter access.
 * @param onStep Receives each step before that step runs.
 */
internal class HealthRun(
    private val canProbeChapter: suspend () -> Boolean = { true },
    val saveDetails: suspend (PluginDetails?) -> Unit = {},
    private val onStep: (HealthStep) -> Unit
) {
    private val seen = mutableMapOf<HealthStep, HealthOutcome>()

    /** List every step in order and mark any unrun step as skipped. */
    val results get() = HealthStep.entries.associateWith {
        seen[it] ?: HealthOutcome.Skipped
    }

    /**
     * Run one step and record its outcome.
     *
     * Chapter checks can be skipped before progress is reported.
     *
     * @param step Step whose outcome to record.
     * @param block Request that this step makes.
     * @return Value from this step, or null on failure or skip.
     */
    suspend fun <T : Any> step(
        step: HealthStep,
        block: suspend () -> T
    ): T? {
        if (step == HealthStep.Chapter && !canProbeChapter()) {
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

/**
 * Find a novel in one source, then read a sample chapter.
 *
 * @param sources Provides loaded plugins to check.
 * @param key Identity of this installation.
 * @param run Records outcomes and decides whether to check a chapter.
 * @param decodesCover Reports whether a sample cover loads as an image.
 */
internal class HealthProbe(
    private val sources: Sources,
    private val key: SourceKey,
    private val run: HealthRun,
    private val decodesCover: suspend (SourcePicture) -> Boolean
) {
    /** Check a source and read a sample novel if available. */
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
            if (pic == null || !decodesCover(pic)) {
                throw SourceBroken("No cover")
            }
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

/**
 * Choose a source search term from a novel found during a check.
 *
 * A word from a listed title should find at least that novel.
 *
 * @param link Novel to sample, or null if listing found none.
 * @return Longest space-separated title part, empty for an empty
 *     title, or a common word when no novel is available.
 */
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
    if (!chapter(firstChapterPath(novel, novelPath)).hasSample()) {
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
