package io.github.shuretokki.momiji.reader.comic

import io.github.shuretokki.momiji.plugin.SourcePicture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private const val MAX_CONCURRENT_LOADS = 2

internal data class ComicLoad(
    val entry: ComicEntry,
    val openForReading: Boolean,
    val attempt: Int = 0
)

/**
 * Run a bounded queue of comic picture loads until cancelled.
 *
 * Cancel loads for pictures that leave demand. Limit concurrent work
 * to [MAX_CONCURRENT_LOADS].
 *
 * @param demand Ordered picture requests for each loading window.
 * @param needsLoad Checks whether a request still needs work.
 * @param load Fetches or opens a requested picture.
 */
internal suspend fun runComicQueue(
    demand: Flow<List<ComicLoad>>,
    needsLoad: (ComicLoad) -> Boolean,
    load: suspend (ComicLoad) -> Unit
): Unit = coroutineScope {
    val events = Channel<ComicQueueEvent>(Channel.UNLIMITED)
    val _ = launch {
        demand.collect { events.send(ComicQueueEvent.Demand(it)) }
    }
    val queue = ComicQueue(this, events, needsLoad, load)
    for (event in events) queue.accept(event)
}

private sealed interface ComicQueueEvent {
    data class Demand(val loads: List<ComicLoad>) : ComicQueueEvent

    data class Finished(val picture: SourcePicture) : ComicQueueEvent
}

private class ComicQueue(
    private val scope: CoroutineScope,
    private val events: Channel<ComicQueueEvent>,
    private val needsLoad: (ComicLoad) -> Boolean,
    private val load: suspend (ComicLoad) -> Unit
) {
    private val running = mutableMapOf<SourcePicture, Job>()
    private var wanted = emptyList<ComicLoad>()

    fun accept(event: ComicQueueEvent) {
        when (event) {
            is ComicQueueEvent.Demand -> retain(event.loads)

            is ComicQueueEvent.Finished -> {
                val _ = running.remove(event.picture)
            }
        }
        startMissing()
    }

    private fun retain(loads: List<ComicLoad>) {
        wanted = loads
        val keep = loads.map { it.entry.picture }.toSet()
        for ((pic, job) in running) {
            if (pic !in keep) job.cancel()
        }
    }

    private fun startMissing() {
        val pending = wanted.asSequence()
            .filter { it.entry.picture !in running }.filter(needsLoad)
            .take(MAX_CONCURRENT_LOADS - running.size)
        for (req in pending) {
            val pic = req.entry.picture
            val job = scope.launch { load(req) }
            running[pic] = job
            val _ = job.invokeOnCompletion {
                val _ = events.trySend(ComicQueueEvent.Finished(pic))
            }
        }
    }
}
