package io.github.shuretokki.momiji.browse

import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelRecord
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.library.page
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.PluginDetails
import io.github.shuretokki.momiji.plugin.PluginStore
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.healthTestPlugin
import io.github.shuretokki.momiji.plugin.source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowseGenreTest {
    private val plugin = healthTestPlugin
    private val plugins = PluginStore(installed = listOf(plugin))
    private val one = NovelKey(plugin.source, NovelPath("/one"))
    private val two = NovelKey(plugin.source, NovelPath("/two"))

    @Test
    fun titles_distinguishesDotlessIFromEnglishI() {
        val a = record(one, "A").copy(genres = listOf("I"))
        val b = record(two, "B").copy(genres = listOf("ı"))
        val shelf = NovelShelf(listOf(a, b))
        val groups = GenreGroups(
            browseGenres(plugins, shelf, emptyMap(), emptyMap())
        )
        assertEquals(one, groups.titles("i").single().key)
        assertEquals(two, groups.titles("ı").single().key)
    }

    @Test
    fun groupsSourceLabelsAndPreservesTitleIdentity() {
        val kept = NovelRecord(
            one,
            "A title",
            plugin.name,
            genres = listOf(" Fantasy ", " ")
        )
        val cover = "https://example.org/1"
        val links = mapOf(
            plugin.source to listOf(
                NovelLink("Old name", one.path, cover),
                NovelLink("B title", two.path)
            )
        )
        val tags = mapOf(
            one to listOf("Old genre"),
            two to listOf("fantasy", "FANTASY", "Mystery")
        )

        val shelf = NovelShelf(listOf(kept))
        val known = browseGenres(plugins, shelf, links, tags)

        assertEquals(
            listOf("Fantasy", "Mystery"),
            known.map { it.name }
        )
        val (first, next) = known.first().titles
        assertEquals(one.path, first.page().path)
        assertEquals(plugin.source, first.page().source)
        assertEquals("A title", first.name)
        assertEquals(cover, first.cover)
        assertEquals(two, next.key)
        assertNull(next.cover)
        assertEquals(listOf(next), known.last().titles)
    }

    @Test
    fun skipsUninstalledSourcesAndTitlesWithoutLabels() {
        val novel = NovelRecord(one, "A title", plugin.name)
        val known = novel.copy(genres = listOf("Fantasy"))
        val empty = browseGenres(
            plugins,
            NovelShelf(listOf(novel)),
            emptyMap(),
            emptyMap()
        )
        val gone = browseGenres(
            PluginStore(),
            NovelShelf(listOf(known)),
            emptyMap(),
            emptyMap()
        )
        assertTrue(empty.isEmpty())
        assertTrue(gone.isEmpty())
    }

    @Test
    fun usesPluginDefaultsWithoutDeclaringAKind() {
        val first = NovelLink(
            "A title",
            one.path,
            defaultKind = TitleKind.Comic
        )
        val next = NovelLink("B title", two.path)
        val meta = PluginDetails(kind = TitleKind.Novel)
        val src = plugin.copy(details = meta)
        val store = PluginStore(installed = listOf(src))
        val shelf = NovelShelf(listOf(record(one, "A title")))
        val rows = browseGenres(
            store,
            shelf,
            mapOf(plugin.source to listOf(first, next)),
            mapOf(two to listOf("Fantasy"))
        ).single().titles

        assertEquals(TitleKind.Comic, rows[0].kind)
        assertEquals(TitleKind.Novel, rows[1].kind)
        assertNull(rows[0].knownKind)
        assertNull(rows[1].knownKind)
    }

    @Test
    fun keepsKnownKindsOnAMixedSource() {
        val third = NovelKey(plugin.source, NovelPath("/three"))
        val novel = TitleKind.Novel
        val comic = TitleKind.Comic
        val shelf = NovelShelf(
            listOf(
                record(one, "A title").copy(learnedKind = novel),
                record(two, "B title"),
                record(third, "C title").copy(saidKind = comic)
            )
        )
        val links = mapOf(
            plugin.source to listOf(
                NovelLink("A title", one.path, kind = comic),
                NovelLink("B title", two.path, kind = comic),
                NovelLink("C title", third.path)
            )
        )
        val rows = browseGenres(plugins, shelf, links, emptyMap())
            .single().titles

        assertEquals(listOf(novel, comic, comic), rows.map { it.kind })
        assertNull(rows[0].saidKind)
        assertEquals(comic, rows[1].saidKind)
    }

    @Test
    fun infersFormatFromAComicOnlySource() {
        val comic = record(one, "A").copy(saidKind = TitleKind.Comic)
        val shelf = NovelShelf(listOf(comic))
        val link = NovelLink("B", two.path)
        val links = mapOf(plugin.source to listOf(link))
        val rows = browseGenres(
            plugins,
            shelf,
            links,
            mapOf(two to listOf("Fantasy"))
        ).single().titles

        assertEquals(TitleKind.Comic, rows.last().kind)
        assertNull(rows.last().knownKind)
    }

    private fun record(key: NovelKey, name: String) =
        NovelRecord(key, name, plugin.name, genres = listOf("Fantasy"))
}
