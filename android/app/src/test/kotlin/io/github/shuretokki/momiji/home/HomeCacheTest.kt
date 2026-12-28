package io.github.shuretokki.momiji.home

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import io.github.shuretokki.momiji.design.Notices
import io.github.shuretokki.momiji.library.DAY_MS
import io.github.shuretokki.momiji.library.NovelKey
import io.github.shuretokki.momiji.library.NovelShelf
import io.github.shuretokki.momiji.plugin.NovelPath
import io.github.shuretokki.momiji.plugin.source
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HomeCacheTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val row = homePopular("site")

    @Test
    fun isFresh_expiresAtSixHours() {
        val entry = CachedPopular(row.plugin.source, row.novels, 0)
        assertTrue(entry.isFresh(DAY_MS / 4 - 1))
        assertFalse(entry.isFresh(DAY_MS / 4))
    }

    @Test
    fun keepGenres_expiresAndCapsEntries() {
        val key = Offer(row.plugin, row.novels.first()).key
        val old = LearnedGenres(key, listOf("Fantasy"), 0)
        val cache = HomeCache(genres = listOf(old))
        val valid = cache.keepGenres(30 * DAY_MS - 1, emptyList())
        val after = cache.keepGenres(30 * DAY_MS, emptyList())
        assertEquals(listOf(old), valid.genres)
        assertTrue(after.genres.isEmpty())
        val fresh = List(501) { i ->
            val novel = NovelKey(key.source, NovelPath("/novel/$i"))
            LearnedGenres(novel, listOf("Fantasy"), DAY_MS)
        }
        val kept = cache.keepGenres(DAY_MS, fresh)
        assertEquals(fresh.take(500), kept.genres)
    }

    @Test(timeout = 5000)
    fun onOpen_checksChaptersAndReusesFreshRows() = runBlocking {
        val store = store(folder.newFolder().resolve("home.json"))
        val entry = CachedPopular(row.plugin.source, row.novels, 0)
        val _ = store.updateData { it.keepPopular(listOf(entry)) }
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val asked = CompletableDeferred<Unit>()
        var checks = 0
        val vm = HomeViewModel(
            flowOf(listOf(row.plugin)),
            {
                val _ = asked.complete(Unit)
                row.novels
            },
            {
                checks++
                val _ = started.complete(Unit)
                release.await()
            },
            this,
            HomeFeed(now = { DAY_MS / 4 - 1 }, store = store)
        )
        vm.onOpen()
        started.await()
        val shown = vm.offers.first { it.popular.isNotEmpty() }
        assertEquals(row.novels, shown.popular.single().novels)
        assertFalse(asked.isCompleted)
        vm.refresh()
        assertEquals(1, checks)
        assertFalse(asked.isCompleted)
        val _ = release.complete(Unit)
        val _ = vm.refreshState.first { it == HomeRefreshState.Idle }
        vm.refresh()
        asked.await()
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun refresh_keepsCachedRowsVisible() = runBlocking {
        val store = store(folder.newFolder().resolve("home.json"))
        val slow = homePopular("slow")
        val rows = listOf(row, slow)
        val batch = rows.map {
            CachedPopular(it.plugin.source, it.novels.take(1), 0)
        }
        val _ = store.updateData { it.keepPopular(batch) }
        val fast = CompletableDeferred<Unit>()
        val gate = CompletableDeferred<Unit>()
        val vm = HomeViewModel(
            flowOf(rows.map { it.plugin }),
            { p ->
                if (p == slow.plugin) {
                    gate.await()
                    slow.novels
                } else {
                    val _ = fast.complete(Unit)
                    row.novels
                }
            },
            {},
            this,
            HomeFeed(now = { DAY_MS / 4 - 1 }, store = store)
        )
        val shown = vm.offers.first { it.popular.isNotEmpty() }
        assertEquals(
            batch.map { it.novels },
            shown.popular.map { it.novels }
        )
        assertFalse(fast.isCompleted)
        val _ = vm.refreshState.first { it == HomeRefreshState.Idle }
        vm.refresh()
        fast.await()
        assertEquals(shown.popular, vm.offers.value.popular)
        val _ = gate.complete(Unit)
        val after = vm.offers.first { it.waiting == 0 }
        assertEquals(rows, after.popular)
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun setHiddenAloud_recoversDamageAndPersistsUndo() = runBlocking {
        val file = folder.newFile("home.json")
        file.writeText("broken json")
        val store = store(file)
        assertEquals(HomeCache(), store.data.first())
        val novel = homeHidden(row)
        val notices = Notices()
        store.setHiddenAloud(novel, notices)
        assertEquals(listOf(novel), file.readCache().hidden)
        checkNotNull(notices.all.first().action).run()
        assertTrue(file.readCache().hidden.isEmpty())
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun restore_keepsOrderAndWorksWithoutPlugin() = runBlocking {
        val file = folder.newFolder().resolve("home.json")
        val store = store(file)
        val gone = homePopular("gone").let { row ->
            row.copy(plugin = row.plugin.copy(name = "Removed site"))
        }
        val newer = homeHidden(row, hiddenAtMs = 2)
        val older = homeHidden(gone, hiddenAtMs = 1)
        val _ = store.updateData { it.hide(newer).hide(older) }
        val first = file.readCache().hidden
        assertEquals(listOf(newer, older), first)
        assertEquals("Removed site", first.last().sourceName)
        val notices = Notices()
        store.setHiddenAloud(older, notices, hide = false)
        val undo = checkNotNull(notices.all.first().action)
        assertEquals(listOf(newer), file.readCache().hidden)
        val added = homeHidden(row, index = 1, hiddenAtMs = 3)
        val _ = store.updateData { it.hide(added) }
        undo.run()
        val after = file.readCache().hidden
        assertEquals(listOf(added, newer, older), after)
        coroutineContext.cancelChildren()
    }

    @Test(timeout = 5000)
    fun restore_updatesHomeWithoutFetchingPopularRows() = runBlocking {
        val store = store(folder.newFolder().resolve("home.json"))
        val novel = homeHidden(row)
        val saved = CachedPopular(row.plugin.source, row.novels, 0)
        val _ = store.updateData {
            it.keepPopular(listOf(saved)).hide(novel)
        }
        val vm = HomeViewModel(
            flowOf(listOf(row.plugin)),
            { error("Home asked a source with a fresh list") },
            {},
            this,
            HomeFeed(now = { DAY_MS / 4 - 1 }, store = store)
        )
        val first = vm.offers.first { it.popular.isNotEmpty() }
        vm.onOpen()
        val shelf = NovelShelf()
        val picks = suggest(first.popular, shelf, 0, first.cache)
        assertFalse(picks.mixed.any { it.key == novel.key })
        val notices = Notices()
        store.setHiddenAloud(novel, notices, hide = false)
        vm.onOpen()
        val after = vm.offers.first { it.cache.hidden.isEmpty() }
        val shown = suggest(after.popular, shelf, 0, after.cache)
        assertTrue(shown.mixed.any { it.key == novel.key })
        checkNotNull(notices.all.first().action).run()
        val again = vm.offers.first { it.cache.hidden.isNotEmpty() }
        val hidden = suggest(again.popular, shelf, 0, again.cache)
        assertFalse(hidden.mixed.any { it.key == novel.key })
        coroutineContext.cancelChildren()
    }

    private fun CoroutineScope.store(file: File) =
        DataStoreFactory.create(
            OkioStorage(FileSystem.SYSTEM, CacheCodec) {
                file.toOkioPath()
            },
            ReplaceFileCorruptionHandler { HomeCache() },
            scope = this
        )
}

private suspend fun File.readCache() = inputStream().use {
    HomeCacheSerializer.readFrom(it)
}

private object CacheCodec : OkioSerializer<HomeCache> {
    override val defaultValue = HomeCacheSerializer.defaultValue

    override suspend fun readFrom(source: BufferedSource) =
        HomeCacheSerializer.readFrom(source.inputStream())

    override suspend fun writeTo(t: HomeCache, sink: BufferedSink) =
        HomeCacheSerializer.writeTo(t, sink.outputStream())
}
