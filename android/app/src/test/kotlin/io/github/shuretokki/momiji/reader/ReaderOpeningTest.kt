package io.github.shuretokki.momiji.reader

import io.github.shuretokki.momiji.library.ReadingPlace
import io.github.shuretokki.momiji.navigation.ReadPage
import io.github.shuretokki.momiji.navigation.readerState
import io.github.shuretokki.momiji.plugin.ChapterContent
import io.github.shuretokki.momiji.plugin.ChapterLink
import io.github.shuretokki.momiji.plugin.ChapterPath
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.PluginDetails
import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.TitleKind
import io.github.shuretokki.momiji.plugin.healthTestPlugin
import io.github.shuretokki.momiji.plugin.source
import io.github.shuretokki.momiji.routes.NovelPage
import io.github.shuretokki.momiji.source.LoadState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val TEST_TIMEOUT_MS = 5_000L

class ReaderOpeningTest {
    private val opened = mutableListOf<String>()
    private val links =
        (1..3).map { ChapterLink("Chapter $it", ChapterPath("/$it")) }
    private var blocks: List<ChapterBlock> =
        listOf(ChapterBlock.Separator)
    private val kept = mutableListOf<ReadingPlace>()
    private val observations = mutableListOf<TitleKind?>()
    private var finished = emptySet<ChapterPath>()
    private val store = object : ReaderStore {
        override val settings = flowOf(ReaderSettings())

        override suspend fun edit(
            change: (ReaderSettings) -> ReaderSettings
        ) = Unit

        override suspend fun progress() = ReaderProgress()

        override suspend fun addDuration(elapsedMs: Long) = Unit

        override suspend fun keep(
            place: ReadingPlace,
            finished: Set<ChapterPath>,
            learned: TitleKind?
        ) {
            val _ = kept.add(place)
            val _ = observations.add(learned)
            this@ReaderOpeningTest.finished += finished
        }
    }

    @Test(timeout = TEST_TIMEOUT_MS)
    fun withoutPrefetch_opensOnlyChosenChapters() = readerTest {
        val vm = reader(state("/1").copy(allowsChapterPrefetch = false))
        val s = vm.ready("/1")
        vm.loadAhead()
        vm.extend()
        repeat(9) { yield() }
        assertEquals(listOf("/1"), opened)
        assertEquals("Chapter 2", s.ways.next)
        vm.move(1)
        val _ = vm.ready("/2")
        assertEquals(listOf("/1", "/2"), opened)
    }

    @Test(timeout = TEST_TIMEOUT_MS)
    fun signedIn_requiresDeclaredOptInToReadAhead() = readerTest {
        val p = healthTestPlugin.copy(
            hosts = healthTestPlugin.hosts.copy(signedIn = true)
        )
        val route = ReadPage(
            NovelPage(p.source, NovelPath("/novel"), "Novel", null),
            ReadingPlace(ChapterPath("/1"), "Chapter 1", 1)
        )
        for (marks in listOf(null, false)) {
            val meta = marks?.let {
                PluginDetails(openingMarksRead = it)
            }
            val vm = reader(readerState(route, p.copy(details = meta)))
            val _ = vm.ready("/1")
            vm.loadAhead()
            yield()
            assertEquals(marks == false, "/2" in opened)
            opened.clear()
        }
    }

    @Test(timeout = TEST_TIMEOUT_MS)
    fun chapterMissingFromList_keepsKnownNameAndPage() = readerTest {
        val start = ReadingPlace(ChapterPath("/9"), "Chapter 9", 4)
        val vm = reader(state("/9").copy(start = start))
        val s = vm.ready("/9")
        val part = checkNotNull(s.strip).chapters.single()
        vm.keepPlace(Spot(part, 0, 0), offsetPx = 5, finished = false)
        while (kept.isEmpty()) yield()
        assertEquals("Chapter 9", kept.last().name)
        assertEquals(4, kept.last().listPage)
        assertEquals(5, kept.last().offsetPx)
    }

    @Test(timeout = TEST_TIMEOUT_MS)
    fun emptyChapter_isNeverRead() = readerTest {
        blocks = emptyList()
        val vm = reader(state("/1"))
        val s = vm.ready("/1")
        val part = checkNotNull(s.strip).chapters.single()
        vm.keepPlace(Spot(part, 0, 0), offsetPx = 0, finished = true)
        vm.move(1)
        repeat(9) { yield() }
        assertTrue(kept.isEmpty())
        assertTrue(finished.isEmpty())
        assertEquals(null, vm.state.value.from)
    }

    @Test(timeout = TEST_TIMEOUT_MS)
    fun prefetch_learnsOnlyWhenAnOpenedChapterIsSaved() = readerTest {
        val vm = reader(state("/1"))
        val _ = vm.ready("/1")
        val key = SourceKey("https://list.example", "src")
        blocks = ChapterContent.Pictures(listOf("https://img.test/1"))
            .blocks(key, ChapterPath("/2"), null)

        vm.loadAhead()
        while ("/2" !in opened) yield()
        assertTrue(observations.isEmpty())

        vm.open(ChapterPath("/2"))
        val s = vm.ready("/2")
        assertTrue(observations.isEmpty())
        val part = checkNotNull(s.strip).chapters.single()
        vm.keepPlace(Spot(part, 0, 0), 0, finished = false)
        while (observations.isEmpty()) yield()
        assertEquals(listOf(TitleKind.Comic), observations)
        assertEquals(ChapterPath("/2"), kept.single().path)
    }

    @Test(timeout = TEST_TIMEOUT_MS)
    fun illustratedHtml_teachesNovel() = readerTest {
        val key = SourceKey("https://list.example", "src")
        val path = ChapterPath("/1")
        blocks = ChapterContent.Text("<img src='https://img.test/a'>")
            .blocks(key, path, null)
        val vm = reader(state(path.text))
        val part = checkNotNull(vm.ready(path.text).strip)
            .chapters.single()
        vm.keepPlace(Spot(part, 0, 0), 0, finished = false)
        while (observations.isEmpty()) yield()
        assertEquals(listOf(TitleKind.Novel), observations)
    }

    private fun state(path: String) =
        ReaderState("Source", ChapterPath(path), ChapterList(1))

    private fun CoroutineScope.reader(state: ReaderState) =
        ReaderViewModel(
            state,
            fetchBlocks = {
                val _ = opened.add(it.text)
                blocks
            },
            fetchList = { ChapterList(it, chapters = links) },
            saveHost = { _, _ -> },
            store,
            this
        )

    private fun readerTest(body: suspend CoroutineScope.() -> Unit) =
        runBlocking {
            body()
            coroutineContext.cancelChildren()
        }

    private suspend fun ReaderViewModel.ready(path: String) =
        state.first {
            it.path.text == path && it.blocks is LoadState.Ready &&
                it.listLoad is LoadState.Ready
        }
}
