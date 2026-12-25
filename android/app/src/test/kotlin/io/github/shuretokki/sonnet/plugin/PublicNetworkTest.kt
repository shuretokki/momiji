package io.github.shuretokki.sonnet.plugin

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
    fun load_blocksUnknownRedirectBeforeConnecting() = runBlocking {
        MockWebServer().use { src ->
            MockWebServer().use { dst ->
                val loop = InetAddress.getByName("127.0.0.1")
                src.start(loop, 0)
                dst.start(loop, 0)
                val site = "http://example.com:${src.port}"
                val dest = "http://cdn.example.org:${dst.port}/picture"
                src.enqueue(
                    MockResponse.Builder().code(HTTP_MOVED_TEMP)
                        .addHeader("Location", dest).build()
                )
                dst.enqueue(MockResponse(body = "unexpected request"))
                val hosts = CallHosts(HostRules(site))
                val pages = PageLoader("test", Dispatchers.IO)
                val http = pages.newPluginClient().newBuilder()
                    .dns(Dns { listOf(loop) }).build()
                val req = PluginMessage.Fetch(
                    id = 1,
                    url = site,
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
