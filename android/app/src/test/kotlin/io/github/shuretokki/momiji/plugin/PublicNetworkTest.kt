package io.github.shuretokki.momiji.plugin

import io.github.shuretokki.momiji.verify.VerificationCookies
import java.io.IOException
import java.net.HttpURLConnection.HTTP_MOVED_TEMP
import java.net.InetAddress
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PublicNetworkTest {
    @Test
    fun lookup_filtersNonPublicAddresses() {
        val local = listOf(
            "0.0.0.0", "127.0.0.1", "169.254.1.2", "10.0.0.1",
            "224.0.0.1", "100.64.0.1", "100.127.255.255", "::",
            "::1", "fe80::1", "fc00::1", "fd00::1", "ff02::1"
        ).map(InetAddress::getByName)
        val valid = listOf("8.8.8.8", "2001:4860::1")
            .map(InetAddress::getByName)
        val dns = PublicDns { local + valid }
        assertEquals(valid, dns.lookup("example.com"))
        val _ = assertThrows(UnknownHostException::class.java) {
            val _ = PublicDns { local }.lookup("example.com")
        }
    }

    @Test
    fun lookup_filtersSpecialIpv4RangeBoundaries() {
        val blocked = listOf(
            "0.0.0.1", "0.255.255.255",
            "192.0.0.0", "192.0.0.255", "192.0.2.0", "192.0.2.255",
            "192.88.99.0", "192.88.99.255", "198.18.0.0",
            "198.19.255.255", "198.51.100.0", "198.51.100.255",
            "203.0.113.0", "203.0.113.255", "240.0.0.0",
            "255.255.255.255"
        )
        val valid = listOf(
            "1.0.0.0", "191.255.255.255", "192.0.1.0", "192.0.1.255",
            "192.0.3.0", "192.88.98.255", "192.88.100.0",
            "198.17.255.255", "198.20.0.0", "198.51.99.255",
            "198.51.101.0", "203.0.112.255", "203.0.114.0"
        )
        assertPublicAddresses(blocked, valid)
    }

    @Test
    fun lookup_filtersIpv6PrefixesAndNonPublicEmbeddedIpv4() {
        val blocked = listOf(
            "100::", "100::ffff:ffff:ffff:ffff", "2001:db8::",
            "2001:db8:ffff:ffff:ffff:ffff:ffff:ffff",
            "::a00:0", "64:ff9b::a00:0", "2002:a00:0::",
            "::c000:2ff", "64:ff9b::c000:2ff", "2002:c000:2ff::"
        )
        val valid = listOf(
            "ff:ffff:ffff:ffff:ffff:ffff:ffff:ffff", "100:0:0:1::",
            "2001:db7:ffff:ffff:ffff:ffff:ffff:ffff", "2001:db9::",
            "::808:808", "64:ff9b::808:808", "2002:808:808::",
            "::1:a00:0", "64:ff9b::1:a00:0", "2003:a00:0::"
        )
        assertPublicAddresses(blocked, valid)
    }

    private fun assertPublicAddresses(
        blocked: List<String>,
        allowed: List<String>
    ) {
        val ips = allowed.map(InetAddress::getByName)
        val dns = PublicDns {
            blocked.map(InetAddress::getByName) + ips
        }
        assertEquals(ips, dns.lookup("example.com"))
    }

    @Test
    fun load_blocksUnknownRedirectBeforeConnecting() = runBlocking {
        MockWebServer().use { src ->
            MockWebServer().use { dst ->
                val loop = InetAddress.getByName("127.0.0.1")
                src.start(loop, 0)
                dst.start(loop, 0)
                val site = PluginSite("http://example.com:${src.port}")
                val dest = "http://cdn.example.org:${dst.port}/picture"
                src.enqueue(
                    MockResponse.Builder().code(HTTP_MOVED_TEMP)
                        .addHeader("Location", dest).build()
                )
                dst.enqueue(MockResponse(body = "unexpected request"))
                val hosts = CallHosts(HostRules(site))
                val pages = PageLoader({ "test" }, Dispatchers.IO)
                val cookies = VerificationCookies { null }
                val http = pages.newPluginClient(cookies).newBuilder()
                    .dns(Dns { listOf(loop) }).build()
                val req = PluginMessage.Fetch(
                    id = 1,
                    url = site.text,
                    method = "GET",
                    headers = emptyMap(),
                    body = null
                )
                val page = pages.load(req, http, hosts.check)
                val err = assertThrows(IOException::class.java) {
                    val _ = page.getOrThrow()
                }
                assertEquals("Blocked plugin host", err.message)
                assertEquals(1, src.requestCount)
                assertEquals(0, dst.requestCount)
                val need =
                    assertThrows(HostApprovalNeeded::class.java) {
                        hosts.requireApproval()
                    }
                assertEquals(setOf("example.org"), need.hosts)
            }
        }
    }
}
