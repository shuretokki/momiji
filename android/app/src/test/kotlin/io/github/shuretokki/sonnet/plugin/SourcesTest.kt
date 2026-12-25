package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SourcesTest {
    @Test
    fun revisions_closesSourceWhenSettingChanges() {
        val p = InstalledPlugin(
            id = "id",
            name = "Name",
            site = "https://example.test",
            lang = "English",
            iconUrl = "icon",
            listUrl = "url",
            current = Revision("1", "a"),
            hosts = HostRules("web")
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
