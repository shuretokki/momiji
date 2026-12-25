package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

class PluginSource internal constructor(
    private val runner: PluginRunner
) : AutoCloseable {
    suspend fun filters(): Map<String, SourceFilter> =
        runner.run(PluginCall.Filters) { json, _ ->
            decodeSourceFilters(json)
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

    suspend fun novel(path: String): SourceNovel =
        runner.run(PluginCall.Novel(path)) { json, hosts ->
            val novel = decode<SourceNovel>(json)
            novel.copy(cover = hosts.image(novel.cover))
        }

    suspend fun chapters(
        path: String,
        page: String
    ): List<ChapterLink> =
        runner.run(PluginCall.Chapters(path, page)) { json, _ ->
            decode<ChapterPage>(json).chapters
        }

    suspend fun chapter(path: String): ChapterContent =
        runner.run(PluginCall.Chapter(path)) { json, hosts ->
            when (val body = decode<ChapterContent>(json)) {
                is ChapterContent.Text -> body

                is ChapterContent.Pictures ->
                    body.copy(urls = body.urls.mapNotNull(hosts::image))
            }
        }

    private suspend fun links(call: PluginCall): List<NovelLink> =
        runner.run(call) { json, hosts ->
            decode<List<NovelLink>>(json)
                .map { it.copy(cover = hosts.image(it.cover)) }
        }

    private inline fun <reified T> decode(json: JsonElement): T = try {
        sourceResultJson.decodeFromJsonElement<T>(json)
    } catch (e: IllegalArgumentException) {
        throw SourceBroken("Plugin call failed", e)
    }

    override fun close() = runner.close()
}
