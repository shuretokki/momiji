package io.github.shuretokki.momiji.plugin

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

/** Option name that a plugin reads when it can list new novels. */
internal const val LATEST_OPTION = "showLatestNovels"

/**
 * Read source data from one loaded plugin.
 *
 * @param runner Executes calls for this loaded plugin.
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

    /**
     * Read a plugin's declared image request headers once per load.
     *
     * @return Header names and values, or an empty map if absent.
     */
    internal suspend fun pictureHeaders(): Map<String, String> =
        cachedPictureHeaders ?: pictureLock.withLock {
            cachedPictureHeaders ?: runner.run(
                PluginCall.PictureHeaders
            ) { json, _ ->
                decode<Map<String, String>>(json)
            }.also { cachedPictureHeaders = it }
        }

    /**
     * Read supported browse filters with their source defaults.
     *
     * @return Filters by key, or an empty map when none are usable.
     */
    suspend fun filters(): Map<String, SourceFilter> =
        runner.run(PluginCall.Filters) { json, _ ->
            decodeSourceFilters(json)
        }

    /**
     * Read controls a person can use to configure this plugin.
     *
     * @return Settings by storage key, or an empty map if absent.
     */
    suspend fun settings(): Map<String, PluginSetting> =
        runner.run(PluginCall.Settings) { json, _ ->
            decode<Map<String, PluginSetting>>(json)
        }

    /**
     * Read account, reading and title metadata once per loaded plugin.
     *
     * @return Declared details, or null if every field is unset.
     */
    internal suspend fun details(): PluginDetails? =
        detailsLock.withLock {
            val meta = cachedDetails ?: runner.run(
                PluginCall.Details
            ) { json, _ ->
                decode<PluginDetails>(json)
            }.also { cachedDetails = it }
            meta.takeUnless { it == PluginDetails() }
        }

    /**
     * List novels in popular or latest order with optional filters.
     *
     * @param page Page number, starting at one.
     * @param latest Whether to request latest instead of popular.
     * @param filters Filters by key, or null to use source defaults.
     * @return Links on this page, or an empty list when none are found.
     */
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

    /**
     * Find one page of novels using this plugin's search.
     *
     * @param term Text sent to this source as supplied.
     * @param page Page number, starting at one.
     * @return Matching links, or an empty list when none are found.
     */
    suspend fun search(term: String, page: Int): List<NovelLink> =
        links(PluginCall.Search(term, page))

    private suspend fun links(call: PluginCall): List<NovelLink> {
        val links = runner.run(call) { json, hosts ->
            decode<List<NovelLink>>(json)
                .map { it.copy(cover = hosts.image(it.cover)) }
        }
        if (links.all { it.kind != null }) return links
        val kind = defaultKind()
        return links.map { it.copy(defaultKind = kind) }
    }

    /**
     * Load a novel's details and its initial chapter links.
     *
     * If this novel has no title kind, use this plugin's default.
     * If reading that default raises a plugin error, leave kind unset.
     *
     * @param path Novel identifier as supplied by this source.
     * @return Novel details, with no cover address if unavailable.
     */
    suspend fun novel(path: NovelPath): SourceNovel {
        val page = runner.run(
            PluginCall.Novel(path.text)
        ) { json, hosts ->
            val novel = decode<SourceNovel>(json)
            novel.copy(cover = hosts.image(novel.cover))
        }
        return page.copy(kind = page.kind ?: defaultKind())
    }

    /**
     * Load another page of chapter links for a novel.
     *
     * Call this only for sources that offer chapter pages.
     *
     * @param path Novel identifier as supplied by this source.
     * @param page Page identifier in this plugin's format.
     * @return Chapter links, or an empty list if this page has none.
     */
    suspend fun chapters(
        path: NovelPath,
        page: String
    ): List<ChapterLink> =
        runner.run(PluginCall.Chapters(path.text, page)) { json, _ ->
            decode<ChapterPage>(json).chapters
        }

    /**
     * Load a chapter's HTML or its ordered pictures.
     *
     * @param path Chapter identifier as supplied by this source.
     * @return HTML as supplied, or allowed and inline pictures.
     *     A picture list can be empty.
     */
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

private suspend fun PluginSource.defaultKind() = try {
    details()?.kind
} catch (_: PluginException) {
    null
}

private inline fun <reified T> decode(json: JsonElement): T = try {
    sourceResultJson.decodeFromJsonElement<T>(json)
} catch (e: IllegalArgumentException) {
    throw SourceBroken("Plugin call failed", e)
}
