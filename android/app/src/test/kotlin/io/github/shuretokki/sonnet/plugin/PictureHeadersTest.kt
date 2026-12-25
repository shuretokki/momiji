package io.github.shuretokki.sonnet.plugin

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PictureHeadersTest {
    private val fallback = PictureHeaders(
        safePictureHeaders(emptyMap(), "Browser"),
        null
    )

    @Test(timeout = 15_000)
    fun lookup_timeoutFallsBackAndReleasesLock() = runBlocking {
        val lock = Mutex()
        val res = pictureHeadersOrFallback(fallback) {
            lock.withLock { awaitCancellation() }
        }
        assertEquals(fallback, res)
        assertTrue(lock.tryLock())
        lock.unlock()
    }

    @Test
    fun lookup_propagatesCallerCancellation() = runBlocking {
        var done = false
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            val _ = pictureHeadersOrFallback(fallback) {
                awaitCancellation()
            }
            done = true
        }
        job.cancelAndJoin()
        assertFalse(done)
    }
}
