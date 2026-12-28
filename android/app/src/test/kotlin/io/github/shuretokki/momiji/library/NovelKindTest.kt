package io.github.shuretokki.momiji.library

import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelLink
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NovelKindTest {
    private val place = ReadingPlace(ChapterPath("/1"), "One", 1)
    private val seed = NovelRecord(
        NovelKey(
            SourceKey("https://list.example", "src"),
            NovelPath("/a")
        ),
        "One",
        "Source",
        saved = true
    )

    @Test
    fun resolveLinkKind_prefersLinkThenShelfThenPlugin() {
        val key = seed.key
        val saved = seed.copy(saidKind = TitleKind.Comic)
        val shelf = NovelShelf(listOf(saved))
        val link = NovelLink(
            seed.name,
            key.path,
            defaultKind = TitleKind.Novel
        )
        assertEquals(
            TitleKind.Comic,
            shelf.resolveLinkKind(link, key.source)
        )
        val novel = link.copy(kind = TitleKind.Novel)
        assertEquals(
            TitleKind.Novel,
            shelf.resolveLinkKind(novel, key.source)
        )
        val other = key.source.copy(id = "other")
        assertEquals(
            TitleKind.Novel,
            shelf.resolveLinkKind(link, other)
        )
        val blank = NovelLink(seed.name, key.path)
        assertNull(shelf.resolveLinkKind(blank, other))
    }

    @Test
    fun hasBothKinds_usesSavedOrStartedRecords() {
        val novel = seed.copy(saidKind = TitleKind.Novel)
        val comic = seed.copy(
            key = seed.key.copy(path = NovelPath("/comic")),
            saved = false,
            learnedKind = TitleKind.Comic
        )
        assertFalse(NovelShelf(listOf(novel, comic)).hasBothKinds)
        val read = comic.copy(place = place)
        assertTrue(NovelShelf(listOf(novel, read)).hasBothKinds)
        assertFalse(NovelShelf(listOf(novel, seed)).hasBothKinds)
    }

    @Test
    fun matchesKind_unknownTitlesOnlyInAll() {
        val all: TitleKind? = null
        assertTrue(all.matchesKind(null))
        for (kind in TitleKind.entries) {
            assertTrue(all.matchesKind(kind))
            assertFalse(kind.matchesKind(null))
            assertTrue(kind.matchesKind(kind))
        }
        assertFalse(TitleKind.Comic.matchesKind(TitleKind.Novel))
    }

    @Test
    fun kind_prefersStatementOverLearning() {
        val novel = seed.copy(saidKind = TitleKind.Novel)
        val read = novel.read(place, 0, 0, learned = TitleKind.Comic)
        assertEquals(TitleKind.Comic, read.learnedKind)
        assertEquals(TitleKind.Novel, read.kind)
        assertTrue(read.copy(saidKind = null).isComic)
    }

    @Test
    fun read_upgradesLearnedNovelOnlyForPictures() {
        assertNull(seed.read(place, 0, 0).kind)
        assertFalse(seed.isComic)
        val novel = seed.read(place, 0, 0, learned = TitleKind.Novel)
        assertEquals(TitleKind.Novel, novel.kind)
        val comic = novel.read(place, 0, 0, learned = TitleKind.Comic)
        assertTrue(comic.isComic)
        val read = comic.read(place, 0, 0, learned = TitleKind.Novel)
        assertEquals(TitleKind.Comic, read.learnedKind)
        val next = read.read(place, 0, 0)
        assertEquals(TitleKind.Comic, next.learnedKind)
    }

    @Test
    fun novelsJson_coercesUnknownNames() = runBlocking {
        val novel = seed.copy(
            saidKind = TitleKind.Novel,
            learnedKind = TitleKind.Comic
        )
        val buf = ByteArrayOutputStream()
        NovelShelfSerializer.writeTo(NovelShelf(listOf(novel)), buf)
        val json = buf.toByteArray().decodeToString()
        assertTrue(json.contains("\"saidKind\":\"novel\""))
        assertTrue(json.contains("\"learnedKind\":\"comic\""))
        val shelf =
            NovelShelfSerializer.readFrom(json.byteInputStream())
        assertEquals(novel, shelf.novels.single())
        val wire = json.replace("\"novel\"", "\"movie\"")
        val got = NovelShelfSerializer.readFrom(wire.byteInputStream())
            .novels.single()
        assertNull(got.saidKind)
        assertEquals(TitleKind.Comic, got.kind)
    }
}
