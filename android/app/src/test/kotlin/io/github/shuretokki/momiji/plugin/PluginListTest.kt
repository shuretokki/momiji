package io.github.shuretokki.momiji.plugin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginListTest {
    @Test
    fun parsePluginList_skipsInvalidEntries() {
        val good = """{"id":"a","name":"A","site":"https://site.test",
            "lang":"English","version":"1","url":"https://js.test/a",
            "iconUrl":"https://host.test/i","future":true}"""
        val bad = good.replace("https://js.test/a", "http://js.test/a")
        val ids = parsePluginList("[$good,{},$bad]").getOrThrow()
            .map { it.id }
        assertEquals(listOf("a"), ids)
        assertTrue(parsePluginList(good).isFailure)
    }

    @Test
    fun isHttps_acceptsBracketsAndRejectsSignIns() {
        assertTrue(isHttps("https://js.test/ArNovel[madara].js"))
        assertFalse(isHttps("https://user:key@js.test/a.js"))
        assertFalse(isHttps("not an address"))
    }
}
