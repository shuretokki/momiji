package io.github.shuretokki.sonnet.verify

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private const val POLL_TIMEOUT_MS = 5_000L

class VerificationCheckTest {
    private val check = VerificationCheck()
    private var cookies: String? = null
    private var done = 0
    private val onDone = { done += 1 }

    @Test
    fun inspect_keepsOpenWithoutCookies() {
        check.watch { cookies }
        check.inspect(onDone)
        assertEquals(0, done)
    }

    @Test
    fun inspect_keepsOpenWithUnchangedClearance() {
        cookies = "cf_clearance=old; settings=light"
        check.watch { cookies }
        cookies = "settings=dark; cf_clearance=old"
        check.inspect(onDone)
        assertEquals(0, done)
    }

    @Test
    fun inspect_finishesWithNewClearance() {
        check.watch { cookies }
        cookies = "settings=dark; cf_clearance=new"
        check.inspect(onDone)
        assertEquals(1, done)
    }

    @Test
    fun inspect_keepsOpenWithOtherCookies() {
        check.watch { cookies }
        cookies = "settings=dark; other_cf_clearance=new"
        check.inspect(onDone)
        assertEquals(0, done)
    }

    @Test
    fun inspect_keepsOpenWhenClearanceIsCleared() {
        cookies = "cf_clearance=old"
        check.watch { cookies }
        cookies = "cf_clearance="
        check.inspect(onDone)
        assertEquals(0, done)
    }

    @Test
    fun inspect_finishesOnceWhenDoneAlsoRuns() {
        cookies = "cf_clearance=old"
        check.watch { cookies }
        cookies = "cf_clearance=new"
        check.inspect(onDone)
        check.inspect(onDone)
        check.finish(onDone)
        assertEquals(1, done)
    }

    @Test
    fun finish_stopsReadingCookiesAfterManualDone() {
        var reads = 0
        check.watch {
            reads += 1
            cookies
        }
        check.finish(onDone)
        cookies = "cf_clearance=new"
        check.inspect(onDone)
        assertEquals(1, reads)
        assertEquals(1, done)
    }

    @Test
    fun finish_stopsAutomaticCompletionAfterLeaving() {
        check.watch { cookies }
        var left = 0
        check.finish { left += 1 }
        cookies = "cf_clearance=new"
        check.inspect(onDone)
        assertEquals(1, left)
        assertEquals(0, done)
    }

    @Test(timeout = POLL_TIMEOUT_MS)
    fun poll_finishesWithoutAnotherPageLoad() = runBlocking {
        check.watch { cookies }
        cookies = "cf_clearance=new"
        check.poll(onDone)
        assertEquals(1, done)
    }
}
