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
    fun resolveLinkKind_prefersLinkThenRecordThenDefaultThenSource() {
        val key = seed.key
        val saved = seed.copy(
            saidKind = TitleKind.Comic,
            learnedKind = TitleKind.Novel
        )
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
        val read = saved.copy(saidKind = null)
        val other = link.copy(path = NovelPath("/undeclared"))
        val comicShelf = NovelShelf(
            listOf(
                saved,
                seed.copy(key = key.copy(path = other.path))
            )
        )
        assertEquals(
            TitleKind.Novel,
            comicShelf.resolveLinkKind(other, key.source)
        )
        assertEquals(
            TitleKind.Novel,
            NovelShelf(listOf(read)).resolveLinkKind(
                link.copy(defaultKind = TitleKind.Comic),
                key.source
            )
        )
        val blank = other.copy(defaultKind = null)
        assertEquals(
            TitleKind.Comic,
            comicShelf.resolveLinkKind(blank, key.source)
        )
    }

    @Test
    fun sourceKind_defaultsToNovelWithoutEvidence() {
        val shelf = NovelShelf(listOf(seed))
        assertEquals(TitleKind.Novel, shelf.sourceKind(seed.key.source))
        assertEquals(
            TitleKind.Novel,
            shelf.resolveLinkKind(
                NovelLink("One", seed.key.path),
                seed.key.source
            )
        )
    }

    @Test
    fun sourceKind_infersComicFromKnownComics() {
        val comic = seed.copy(learnedKind = TitleKind.Comic)
        val shelf = NovelShelf(listOf(seed, comic))
        assertEquals(TitleKind.Comic, shelf.sourceKind(seed.key.source))
    }

    @Test
    fun sourceKind_defaultsToNovelForMixedEvidence() {
        val novel = seed.copy(saidKind = TitleKind.Novel)
        val comic = seed.copy(learnedKind = TitleKind.Comic)
        val shelf = NovelShelf(listOf(novel, comic))
        assertEquals(TitleKind.Novel, shelf.sourceKind(seed.key.source))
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
    fun matchesKind_includesBothFormatsInAll() {
        val all: TitleKind? = null
        for (kind in TitleKind.entries) {
            assertTrue(all.matchesKind(kind))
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
        val start = seed.read(place, 0, 0)
        assertNull(start.learnedKind)
        assertEquals(TitleKind.Novel, start.kind)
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
        val row = novel.copy(sourceKind = TitleKind.Comic)
        NovelShelfSerializer.writeTo(NovelShelf(listOf(row)), buf)
        val json = buf.toByteArray().decodeToString()
        assertTrue(json.contains("\"saidKind\":\"novel\""))
        assertTrue(json.contains("\"learnedKind\":\"comic\""))
        assertFalse(json.contains("sourceKind"))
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
