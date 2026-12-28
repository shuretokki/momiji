package io.github.shuretokki.momiji.browse

import androidx.compose.runtime.Immutable
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.resolveLinkKind
import io.github.shuretokki.momiji.plugin.InstalledPlugin
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.source

/**
 * Group locally known titles by labels supplied by installed sources.
 *
 * If a shelf record has genre labels, use those labels first.
 * Keep format defaults and inferences in transient source metadata.
 *
 * @param plugins Installed sources eligible for browsing.
 * @param shelf Local titles with metadata from their details.
 * @param catalogs Cached catalog titles by source.
 * @param tags Recently learned genres by title.
 * @return Groups by match count, or an empty list if none match.
 */
internal fun browseGenres(
    plugins: PluginStore,
    shelf: NovelShelf,
    catalogs: Map<SourceKey, List<NovelLink>>,
    tags: Map<NovelKey, List<String>>
): List<BrowseGenre> {
    val sources = plugins.installed.associateBy { it.source }
    val titles = catalogMatches(sources, shelf, catalogs, tags)
    for (title in shelf.novels) {
        val id = title.key
        val src = sources[id.source]
        val names = title.genres.takeIf { it.any(String::isNotBlank) }
            ?: tags[id].orEmpty()
        if (src == null || names.none(String::isNotBlank)) continue
        titles[id] = title.copy(genres = names).mergeCatalog(
            titles[id],
            src,
            shelf
        )
    }
    return groupGenres(titles.values.sortedBy { it.name.lowercase() })
}

private fun NovelRecord.mergeCatalog(
    prior: NovelRecord?,
    source: InstalledPlugin,
    shelf: NovelShelf
): NovelRecord {
    val kind = prior?.saidKind.takeIf { knownKind == null }
    return copy(
        sourceName = source.name,
        cover = cover?.takeIf(String::isNotBlank) ?: prior?.cover,
        saidKind = saidKind ?: kind,
        sourceKind = prior?.kind ?: source.details?.kind
            ?: shelf.sourceKind(key.source)
    )
}

private fun catalogMatches(
    sources: Map<SourceKey, InstalledPlugin>,
    shelf: NovelShelf,
    catalogs: Map<SourceKey, List<NovelLink>>,
    tags: Map<NovelKey, List<String>>
): MutableMap<NovelKey, NovelRecord> {
    val known = shelf.novels.asSequence()
        .filter { it.genres.any(String::isNotBlank) }
        .map { it.key }.toSet()
    val titles = mutableMapOf<NovelKey, NovelRecord>()
    for ((key, links) in catalogs) {
        val src = sources[key] ?: continue
        for (link in links) {
            val id = NovelKey(key, link.path)
            val names = tags[id].orEmpty()
            if (id !in known && names.none(String::isNotBlank)) continue
            val entry = link.copy(
                defaultKind = link.defaultKind ?: src.details?.kind
            )
            titles[id] = NovelRecord(
                id,
                link.name,
                src.name,
                cover = link.cover,
                genres = names,
                saidKind = link.kind,
                sourceKind = shelf.resolveLinkKind(entry, key)
            )
        }
    }
    return titles
}

private fun groupGenres(titles: List<NovelRecord>): List<BrowseGenre> {
    val pairs = titles.flatMap { title ->
        title.genres.map(String::trim)
            .filter(String::isNotEmpty).distinctBy(String::lowercase)
            .map { it to title }
    }
    return pairs.groupBy { it.first.lowercase() }.values
        .map { rows ->
            BrowseGenre(
                rows.first().first,
                rows.map { it.second }
            )
        }
        .sortedWith(
            compareByDescending<BrowseGenre> { it.titles.size }
                .thenBy { it.name.lowercase() }
        )
}

/**
 * Keep a source label with titles that explicitly use that label.
 *
 * @property name Display label drawn from a source.
 * @property titles Matching titles in name order.
 */
@Immutable
internal data class BrowseGenre(
    val name: String,
    val titles: List<NovelRecord>
)

/**
 * Share one snapshot of genre matches across Browse pages.
 *
 * @property groups Genres ordered by matching title count.
 */
@Immutable
internal data class GenreGroups(val groups: List<BrowseGenre>) {
    /**
     * Resolve a saved label with its original grouping rule.
     *
     * @param name Genre label, or null for all genres.
     * @return Matching titles, or none for an absent or unknown label.
     */
    fun titles(name: String?): List<NovelRecord> {
        val key = name?.lowercase() ?: return emptyList()
        return groups.find { it.name.lowercase() == key }
            ?.titles.orEmpty()
    }
}
