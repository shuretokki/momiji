package io.github.shuretokki.sonnet.plugin

import java.io.IOException
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SourcePictureTest {
    @Test
    fun cacheKey_includesBothSourceFieldsAndAddress() {
        val key = SourceKey("https://example.org/ab", "c")
        val pic = SourcePicture("https://example.net/p.png", key)
        val split = SourceKey("https://example.org/a", "bc")
        val moved = key.copy(listUrl = "https://example.net/ab")
        assertEquals(pic.cacheKey(), pic.copy().cacheKey())
        assertNotEquals(
            pic.cacheKey(),
            pic.copy(key = split).cacheKey()
        )
        assertNotEquals(
            pic.cacheKey(),
            pic.copy(key = moved).cacheKey()
        )
        assertNotEquals(
            pic.cacheKey(),
            pic.copy(key = key.copy(id = "other")).cacheKey()
        )
        assertNotEquals(
            pic.cacheKey(),
            pic.copy(address = "${pic.address}?v=2").cacheKey()
        )
    }

    @Test
    fun safePictureHeaders_usesBrowserAgentByDefault() {
        val safe = safePictureHeaders(emptyMap(), "Browser")
        assertEquals("Browser", safe["User-Agent"])
    }

    @Test
    fun safePictureHeaders_keepsPluginAgentAndRemovesUnsafeHeaders() {
        val safe = safePictureHeaders(
            mapOf(
                "user-agent" to "Plugin",
                "Referer" to "https://example.org/",
                "hOsT" to "wrong.example.org",
                "Cookie" to "session=wrong",
                "Authorization" to "wrong",
                "Connection" to "X-Hop, X-Other",
                "x-hop" to "wrong",
                "X-Other" to "wrong",
                "TE" to "trailers",
                "Bad Name" to "wrong",
                "X-Invalid" to "line\r\nbreak"
            ),
            "Browser"
        )
        val names = safe.names().map(String::lowercase).toSet()
        assertEquals(setOf("user-agent", "referer"), names)
        assertEquals("Plugin", safe["User-Agent"])
    }

    @Test
    fun pictureHopHeaders_limitsCrossOriginHeaders() {
        val safe = safePictureHeaders(
            mapOf(
                "Referer" to "https://example.org/",
                "X-Site" to "yes"
            ),
            "Browser"
        )
        assertEquals(safe.toList(), pictureHopHeaders(safe, true))
        assertEquals(
            mapOf(
                "User-Agent" to "Browser",
                "Referer" to "https://example.org/"
            ),
            pictureHopHeaders(safe, false).toMap()
        )
    }

    @Test
    fun checkPictureHost_allowsAllowedAndUnknownHttpsHosts() {
        val rules = HostRules(PluginSite("https://example.org"))
        checkPictureHost("https://img.example.org/a".toHttpUrl(), rules)
        checkPictureHost("https://example.net/a".toHttpUrl(), rules)
    }

    @Test
    fun checkPictureHost_rejectsDeniedAndHttpHosts() {
        val rules = HostRules(
            PluginSite("https://example.org"),
            denied = setOf("example.net")
        )
        val urls = listOf(
            "https://example.net/a",
            "http://example.org/a"
        )
        for (addr in urls) {
            val _ = assertThrows(IOException::class.java) {
                checkPictureHost(addr.toHttpUrl(), rules)
            }
        }
    }

    @Test
    fun decodeInlinePicture_decodesBase64AndPercentEscapes() {
        val bytes = byteArrayOf(0, -1, 43)
        assertArrayEquals(
            bytes,
            decodeInlinePicture("data:image/png;base64,AP8r")
        )
        assertArrayEquals(
            bytes,
            decodeInlinePicture("data:image/png,%00%FF+")
        )
    }

    @Test
    fun decodeInlinePicture_rejectsLargeAndNonImagePayloads() {
        val body = "%00".repeat(100_000) + "x".repeat(100_000)
        val urls = listOf("data:image/png,$body", "data:text/html,x")
        for (addr in urls) {
            val _ = assertThrows(IllegalArgumentException::class.java) {
                val _ = decodeInlinePicture(addr)
            }
        }
    }

    @Test
    fun original_dropsThumbnailSizeAndKeepsSpare() {
        val key = SourceKey("https://list.test", "one")

        fun full(name: String) =
            SourcePicture("https://a.test/$name", key).original()
        val pic = full("my-2x4-tale-193x278.jpg?crop=1")
        assertEquals(
            "https://a.test/my-2x4-tale.jpg?crop=1",
            pic.address
        )
        assertEquals(
            "https://a.test/my-2x4-tale-193x278.jpg?crop=1",
            pic.spare
        )
        assertEquals(null, full("cover-large.jpg").spare)
    }
}
