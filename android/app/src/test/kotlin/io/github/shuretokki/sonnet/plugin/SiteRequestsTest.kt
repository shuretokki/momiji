package io.github.shuretokki.sonnet.plugin

import java.io.IOException
import kotlinx.coroutines.CoroutineStart.UNDISPATCHED
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.Headers.Companion.headersOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SiteRequestsTest {
    @Test(timeout = 5000)
    fun run_limitsEachHostAndCancelsWaiters() = runBlocking {
        val sites = SiteRequests { 0L }
        val first = launch(start = UNDISPATCHED) {
            sites.run("a") { awaitCancellation() }
        }
        sites.run("a") {
            val third = launch(start = UNDISPATCHED) {
                sites.run("a") { error("Third request started") }
            }
            assertFalse(third.isCompleted)
            sites.run("b") { Unit }
            third.cancelAndJoin()
        }
        first.cancelAndJoin()
        sites.run("a") { Unit }
    }

    @Test(timeout = 5000)
    fun run_honorsRetryAfterSecondsAndDate() = runBlocking {
        var now = 0L
        val sites = SiteRequests { now }
        sites.remember("a", 429, headersOf(RETRY_AFTER, "86400"))
        val err = runCatching {
            sites.run("a") { Unit }
        }.exceptionOrNull()
        assertTrue(err is IOException)
        assertTrue(err?.message.orEmpty().contains("asked us to wait"))
        now = 3_600_000L
        sites.run("a") { Unit }
        val date = "Thu, 01 Jan 1970 01:00:01 GMT"
        sites.remember("b", 503, headersOf(RETRY_AFTER, date))
        now += 999
        val wait =
            async(start = UNDISPATCHED) { sites.run("b") { now } }
        assertFalse(wait.isCompleted)
        now++
        assertEquals(3_601_000L, wait.await())
    }
}
