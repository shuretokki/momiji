package io.github.shuretokki.momiji.reader.comic

import io.github.shuretokki.momiji.plugin.SourceKey
import io.github.shuretokki.momiji.plugin.SourcePicture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val TEST_TIMEOUT_MS = 5_000L

class ComicLoadTest {
    @Test
    fun runComicQueue_keepsWantedJobsAndLimitsConcurrency() =
        runBlocking { checkQueue() }

    private suspend fun checkQueue() = withTimeout(TEST_TIMEOUT_MS) {
        val loads = List(4) { request(it) }
        val queue = MutableStateFlow(loads.take(3))
        val fake = FakeComicLoader(loads.size)
        val job = launch {
            runComicQueue(queue, fake::needsLoad, fake::load)
        }
        try {
            assertEquals(0, fake.started.receive())
            assertEquals(1, fake.started.receive())
            queue.value = listOf(loads[3], loads[1], loads[2])
            assertEquals(0, fake.cancelled.receive())
            yield()
            assertNull(fake.started.tryReceive().getOrNull())
            val _ = fake.finishCancellation.complete(Unit)
            assertEquals(3, fake.started.receive())
            assertNull(fake.cancelled.tryReceive().getOrNull())
            val _ = fake.loadGates[1].complete(Unit)
            assertEquals(2, fake.started.receive())
            assertEquals(2, fake.peak)
        } finally {
            val _ = fake.finishCancellation.complete(Unit)
            job.cancelAndJoin()
        }
        val a = fake.cancelled.receive()
        val b = fake.cancelled.receive()
        assertEquals(setOf(2, 3), setOf(a, b))
    }

    @Test
    fun comicDemand_opensVisiblePagesAndNeighborsFirst() {
        val entries = List(8) { request(it).entry }
        val loads = comicDemand(entries, 2..3, emptyMap(), true)
        val order = loads.map { it.entry.listIndex }
        val open = loads.filter { it.openForReading }
            .map { it.entry.listIndex }
        assertEquals(listOf(2, 3, 4, 1, 5), order)
        assertEquals(listOf(2, 3, 4, 1), open)
    }

    private fun request(index: Int): ComicLoad {
        val key = SourceKey("https://example.org/list", "comic")
        val pic = SourcePicture("https://example.org/$index.jpg", key)
        return ComicLoad(ComicEntry(index, pic), openForReading = true)
    }
}

private class FakeComicLoader(count: Int) {
    val started = Channel<Int>(Channel.UNLIMITED)
    val cancelled = Channel<Int>(Channel.UNLIMITED)
    val loadGates = List(count) { CompletableDeferred<Unit>() }
    val finishCancellation = CompletableDeferred<Unit>()
    private val done = mutableSetOf<ComicLoad>()
    private var running = 0
    var peak = 0
        private set

    fun needsLoad(req: ComicLoad) = req !in done

    suspend fun load(req: ComicLoad) {
        val idx = req.entry.listIndex
        running++
        peak = maxOf(peak, running)
        try {
            started.send(idx)
            loadGates[idx].await()
            val _ = done.add(req)
        } finally {
            if (!currentCoroutineContext().isActive) {
                val _ = cancelled.trySend(idx)
                if (idx == 0) {
                    withContext(NonCancellable) {
                        finishCancellation.await()
                    }
                }
            }
            running--
        }
    }
}
