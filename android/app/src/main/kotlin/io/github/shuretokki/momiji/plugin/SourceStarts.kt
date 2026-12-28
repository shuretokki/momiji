package io.github.shuretokki.momiji.plugin

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val START_TIMEOUT_MS = 45_000L

internal class SourceStarts<T : AutoCloseable>(
    private val scope: CoroutineScope,
    private val revisions: suspend () -> Set<SourceRevision>,
    private val open: suspend (SourceRevision) -> T,
    private val timeoutMs: Long = START_TIMEOUT_MS
) {
    private val lock = Mutex()
    private val opened = mutableMapOf<SourceRevision, T>()
    private val starting = mutableMapOf<SourceRevision, Deferred<T>>()

    /**
     * Share a loaded plugin or start its installed revision on demand.
     *
     * @param key Identity of an installed plugin.
     * @return Loaded source shared by callers for this revision.
     * @throws SourceBroken If this plugin is gone, changes during
     *     startup or takes too long to start.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun source(key: SourceKey): T {
        val task = lock.withLock {
            val rev = installed().firstOrNull { it.key == key }
                ?: throw SourceBroken("Plugin is no longer installed")
            opened[rev]?.let { return it }
            starting.getOrPut(rev) {
                scope.async(start = CoroutineStart.LAZY) { start(rev) }
            }
        }
        task.join()
        val err = task.getCompletionExceptionOrNull()
        if (err is CancellationException) {
            throw SourceBroken("Plugin changed while it started", err)
        }
        return task.await()
    }

    /**
     * Close open sources and cancel starts for obsolete revisions.
     *
     * @return Installed revisions, or an empty set if none remain.
     */
    suspend fun prune() = lock.withLock { installed() }

    /**
     * Reset shared source state only for a source that is still open.
     *
     * Closes all sources and cancels starts before running [reset].
     *
     * @param source Loaded source that prompted a reset.
     * @param reset Action to reset shared resources while locked.
     */
    suspend fun resetIfOpen(source: T, reset: suspend () -> Unit) {
        lock.withLock {
            if (source in opened.values) {
                retain(emptySet())
                reset()
            }
        }
    }

    private suspend fun installed() = revisions().also(::retain)

    private suspend fun start(rev: SourceRevision): T {
        val job = currentCoroutineContext().job
        var src: T? = null
        try {
            val ready = withTimeoutOrNull(timeoutMs) {
                open(rev).also { src = it }
            } ?: throw SourceBroken("Plugin start timed out")
            lock.withLock {
                job.ensureActive()
                opened[rev] = ready
                src = null
            }
            return ready
        } finally {
            withContext(NonCancellable) {
                lock.withLock {
                    if (starting[rev] === job) {
                        val _ = starting.remove(rev)
                    }
                }
                src?.close()
            }
        }
    }

    private fun retain(keep: Set<SourceRevision>) {
        for (rev in starting.keys - keep) starting.remove(rev)?.cancel()
        opened.retain(keep)
    }
}
