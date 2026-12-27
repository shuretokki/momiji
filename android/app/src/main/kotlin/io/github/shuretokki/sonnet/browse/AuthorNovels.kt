package io.github.shuretokki.sonnet.browse

import io.github.shuretokki.sonnet.plugin.NovelLink
import io.github.shuretokki.sonnet.plugin.PluginSource
import io.github.shuretokki.sonnet.plugin.SourceFilter

/** Novels by one author, listed under whichever name a source knows. */
internal class AuthorNovels(author: String) {
    private val names = authorNames(author)
    private var known: String? = null

    suspend fun links(source: PluginSource, page: Int) =
        links(page, source::byAuthor)

    /**
     * List one page of novels.
     *
     * @param ask Way to list one page for a name.
     * @return Novels, or an empty list when no name finds any.
     */
    suspend fun links(
        page: Int,
        ask: suspend (name: String, page: Int) -> List<NovelLink>
    ): List<NovelLink> {
        for (name in known?.let(::listOf) ?: names) {
            val links = ask(name, page)
            if (links.isNotEmpty()) {
                known = name
                return links
            }
        }
        return emptyList()
    }
}

private val separators = Regex("[,;/&、，]")

/**
 * List names to look for, because sources join several into one text.
 *
 * @param author Author text of a novel.
 * @return That whole text, then each name in it.
 */
internal fun authorNames(author: String): List<String> =
    (listOf(author) + author.split(separators))
        .map(String::trim).filter(String::isNotEmpty).distinct()

private suspend fun PluginSource.byAuthor(
    name: String,
    page: Int
): List<NovelLink> {
    val filters = filters().askingFor(name)
    return if (filters == null) {
        search(name, page)
    } else {
        popular(page, latest = false, filters)
    }
}

private const val AUTHOR_WORD = "author"

/**
 * Fill in a filter that asks for an author.
 *
 * @param name Author to ask for.
 * @return Every filter with that name set, or null when a source has
 *   no such text filter.
 */
internal fun Map<String, SourceFilter>.askingFor(
    name: String
): Map<String, SourceFilter>? {
    val (id, filter) = entries.find { (id, filter) ->
        filter is SourceFilter.Text &&
            "$id ${filter.label}".contains(AUTHOR_WORD, true)
    } ?: return null
    return this +
        (id to (filter as SourceFilter.Text).copy(value = name))
}
