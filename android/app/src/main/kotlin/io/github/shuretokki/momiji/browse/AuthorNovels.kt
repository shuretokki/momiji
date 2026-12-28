package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.PluginSource
import io.github.shuretokki.momiji.plugin.SourceFilter

/**
 * Find novels under whichever name a source knows for one author.
 *
 * @param author Author text, which may contain more than one name.
 */
internal class AuthorNovels(author: String) {
    private val names = authorNames(author)
    private var known: String? = null

    /**
     * Find a page by author filter, or by search if none is available.
     *
     * Later calls reuse whichever name first yields novels.
     *
     * @param source Plugin that lists or searches for novels.
     * @param page Page number, starting at one.
     * @return Novels, or an empty list if no name yields results.
     */
    suspend fun links(source: PluginSource, page: Int) =
        links(page, source::byAuthor)

    /**
     * List one page of novels under a name that yields results.
     *
     * Later calls try only whichever name first yields novels.
     *
     * @param page Page number, starting at one.
     * @param ask Way to list one page for a name.
     * @return Novels, or an empty list if no name yields results.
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
 * @return Trimmed full text followed by distinct names, or an empty
 *     list for blank text.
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
 * Uses whichever text filter first matches `author` in its key or
 * label, regardless of case.
 *
 * @param name Author to ask for.
 * @return All filters with that one value changed, or null when no
 *     filter matches.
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
