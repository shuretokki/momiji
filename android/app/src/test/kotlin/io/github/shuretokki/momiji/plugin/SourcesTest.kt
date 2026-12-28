package io.github.shuretokki.momiji.plugin

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val TEST_TIMEOUT_MS = 5_000L
private const val TEST_START_TIMEOUT_MS = 100L

class SourcesTest {
    private val rev = PluginStore(installed = listOf(healthTestPlugin))
        .revisions().single()

    @Test
    fun source_sharesStartWithoutBlockingOtherPlugins() = runBlocking {
        withTimeout(TEST_TIMEOUT_MS) {
            val other = rev.copy(key = rev.key.copy(id = "other"))
            val begun = CompletableDeferred<Unit>()
            val ready = CompletableDeferred<Unit>()
            var count = 0
            val open: suspend (SourceRevision) -> AutoCloseable = {
                if (it == rev) {
                    count++
                    val _ = begun.complete(Unit)
                    ready.await()
                }
                AutoCloseable {}
            }
            val starts = SourceStarts(this, { setOf(rev, other) }, open)
            val first = async { starts.source(rev.key) }
            begun.await()
            val next = async(start = CoroutineStart.UNDISPATCHED) {
                starts.source(rev.key)
            }
            val src = starts.source(other.key)
            assertSame(src, starts.source(other.key))
            val _ = ready.complete(Unit)
            assertSame(first.await(), next.await())
            assertEquals(1, count)
        }
    }

    @Test
    fun source_timesOutAndCancelsStart() = runBlocking {
        supervisorScope {
            var ended = false
            val open: suspend (SourceRevision) -> AutoCloseable = {
                try {
                    awaitCancellation()
                } finally {
                    ended = true
                }
            }
            val starts = SourceStarts(
                this,
                { setOf(rev) },
                open,
                TEST_START_TIMEOUT_MS
            )
            try {
                val _ = starts.source(rev.key)
                fail("Expected a startup timeout")
            } catch (_: SourceBroken) {
                assertTrue(ended)
            }
        }
    }

    @Test(timeout = TEST_TIMEOUT_MS)
    fun source_failsWhenPluginChangesDuringStart() = runBlocking {
        supervisorScope {
            var installed = setOf(rev)
            val open: suspend (SourceRevision) -> AutoCloseable = {
                awaitCancellation()
            }
            val starts = SourceStarts(this, { installed }, open)
            val first = async(start = CoroutineStart.UNDISPATCHED) {
                runCatching { starts.source(rev.key) }
            }
            installed = emptySet()
            val _ = starts.prune()
            val err = first.await().exceptionOrNull()
            assertTrue(err is SourceBroken)
        }
    }

    @Test
    fun revisions_closesSourceWhenSettingChanges() {
        val p = InstalledPlugin(
            id = "id",
            name = "Name",
            site = PluginSite("https://example.test"),
            lang = "English",
            iconUrl = "icon",
            listUrl = "url",
            current = Revision("1", "a"),
            hosts = HostRules(PluginSite("web"))
        )
        val db = PluginStore(installed = listOf(p))
        val first = db.revisions().single()
        val saved = mapOf("hide" to JsonPrimitive(false))
        val next = db.copy(installed = listOf(p.copy(settings = saved)))
            .revisions()
        assertNotEquals(first, next.single())

        var calls = 0
        val src = AutoCloseable { calls++ }
        val cache = mutableMapOf(first to src)
        cache.retain(next)
        assertEquals(1, calls)
        assertEquals(0, cache.size)
    }

    @Test
    fun keepsMatchingSourceAndClosesStaleSources() {
        val first = SourceRevision(
            SourceKey("url", "id"),
            Revision("1", "a"),
            HostRules(PluginSite("web"))
        )
        val next = first.copy(revision = Revision("1", "b"))
        val other = next.copy(hosts = HostRules(PluginSite("alt")))
        var count = 0
        val cache = mutableMapOf<SourceRevision, AutoCloseable>()
        for (rev in listOf(first, next, other)) {
            cache.retain(setOf(rev))
            val src = cache.getOrPut(rev) { AutoCloseable { count++ } }
            cache.retain(setOf(rev))
            assertSame(src, cache[rev])
        }
        cache.retain(emptySet())
        assertEquals(3, count)
    }
}
