package io.github.shuretokki.sonnet.plugin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SourcesTest {
    @Test
    fun keepsMatchingSourceAndClosesStaleSources() {
        val first = SourceRevision(
            SourceKey("url", "id"),
            Revision("1", "a"),
            HostRules("web")
        )
        val next = first.copy(revision = Revision("1", "b"))
        val other = next.copy(hosts = HostRules("alt"))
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
