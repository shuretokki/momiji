package io.github.shuretokki.sonnet.plugin

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

/** Option name that a plugin reads when it can list new novels. */
internal const val LATEST_OPTION = "showLatestNovels"

/**
 * One loaded plugin.
 *
 * @property hasLatest Whether this plugin can list its latest novels.
 */
class PluginSource internal constructor(
    private val runner: PluginRunner,
    val hasLatest: Boolean
) : AutoCloseable {
    internal val cookies get() = runner.cookies
    private val pictureLock = Mutex()
    private val detailsLock = Mutex()
    private var cachedDetails: PluginDetails? = null

    @Volatile
    private var cachedPictureHeaders: Map<String, String>? = null

    internal suspend fun pictureHeaders(): Map<String, String> =
        cachedPictureHeaders ?: pictureLock.withLock {
            cachedPictureHeaders ?: runner.run(
                PluginCall.PictureHeaders
            ) { json, _ ->
                decode<Map<String, String>>(json)
            }.also { cachedPictureHeaders = it }
        }

    suspend fun filters(): Map<String, SourceFilter> =
        runner.run(PluginCall.Filters) { json, _ ->
            decodeSourceFilters(json)
        }

    suspend fun settings(): Map<String, PluginSetting> =
        runner.run(PluginCall.Settings) { json, _ ->
            decode<Map<String, PluginSetting>>(json)
        }

    internal suspend fun details(): PluginDetails? =
        detailsLock.withLock {
            val meta = cachedDetails ?: runner.run(
                PluginCall.Details
            ) { json, _ ->
                decode<PluginDetails>(json)
            }.also { cachedDetails = it }
            meta.takeUnless { it == PluginDetails() }
        }

    suspend fun popular(
        page: Int,
        latest: Boolean,
        filters: Map<String, SourceFilter>? = null
    ): List<NovelLink> = links(
        PluginCall.Popular(
            page,
            latest,
            filters?.let(::encodeFilterValues)
        )
    )

    suspend fun search(term: String, page: Int): List<NovelLink> =
        links(PluginCall.Search(term, page))

    private suspend fun links(call: PluginCall): List<NovelLink> =
        runner.run(call) { json, hosts ->
            decode<List<NovelLink>>(json)
                .map { it.copy(cover = hosts.image(it.cover)) }
        }

    suspend fun novel(path: NovelPath): SourceNovel {
        val page = runner.run(
            PluginCall.Novel(path.text)
        ) { json, hosts ->
            val novel = decode<SourceNovel>(json)
            novel.copy(cover = hosts.image(novel.cover))
        }
        val kind = try {
            page.kind ?: details()?.kind
        } catch (_: PluginException) {
            null
        }
        return page.copy(kind = kind)
    }

    suspend fun chapters(
        path: NovelPath,
        page: String
    ): List<ChapterLink> =
        runner.run(PluginCall.Chapters(path.text, page)) { json, _ ->
            decode<ChapterPage>(json).chapters
        }

    suspend fun chapter(path: ChapterPath): ChapterContent =
        runner.run(PluginCall.Chapter(path.text)) { json, hosts ->
            when (val body = decode<ChapterContent>(json)) {
                is ChapterContent.Text -> body

                is ChapterContent.Pictures ->
                    body.copy(
                        urls = body.urls.mapNotNull { addr ->
                            addr.takeIf {
                                it.startsWith("data:image/", true)
                            } ?: hosts.image(addr)
                        }
                    )
            }
        }

    override fun close() = runner.close()
}

private inline fun <reified T> decode(json: JsonElement): T = try {
    sourceResultJson.decodeFromJsonElement<T>(json)
} catch (e: IllegalArgumentException) {
    throw SourceBroken("Plugin call failed", e)
}
