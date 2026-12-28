package io.github.shuretokki.momiji.plugin

import io.github.shuretokki.momiji.verify.SiteAccount
import io.github.shuretokki.momiji.verify.VerificationCookies
import java.net.HttpURLConnection.HTTP_MOVED_TEMP
import java.net.HttpURLConnection.HTTP_OK
import java.net.HttpURLConnection.HTTP_UNAVAILABLE
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationCookiesTest {
    private val site = "https://example.com/books/one".toHttpUrl()
    private val rules = HostRules(PluginSite(site.toString()))

    @Test
    fun intercept_usesCookiesOnlyForVerifiedOrigin() {
        val cookies = VerificationCookies { "clearance=web" }
        val http = client(cookies)
        assertNull(send(http).header("Cookie"))
        cookies.allowOrigin(site)
        val other = send(http, "https://example.com:8443/books/one")
        assertNull(other.header("Cookie"))
        assertEquals("clearance=web", send(http).header("Cookie"))
    }

    @Test
    fun intercept_sharesSignInWithHostsOfOneSite() {
        val account = SiteAccount("demo", site) { "key=web" }
        val cookies = VerificationCookies(account) { "key=shared" }
        val http = client(cookies)
        val api = send(http, "https://api.example.com/v1")
        assertEquals("key=web", api.header("Cookie"))
        val other = send(http, "https://example.org/")
        assertNull(other.header("Cookie"))
        val open = send(http, "http://api.example.com/v1")
        assertNull(open.header("Cookie"))
        assertEquals("demo", cookies.profileFor(site))
    }

    @Test
    fun intercept_sharesOnlyClearanceWithOtherPlugins() {
        val req = send(
            client(VerificationCookies { "key=a; cf_clearance=web" })
        )
        assertEquals("cf_clearance=web", req.header("Cookie"))
    }

    @Test
    fun intercept_remembersClearanceAfterRestart() {
        val cookies = VerificationCookies { "cf_clearance=web" }
        val req = send(client(cookies))
        assertEquals("cf_clearance=web", req.header("Cookie"))
        assertEquals("WebView", req.header("User-Agent"))
    }

    @Test
    fun intercept_prefersWebViewCookieAndUserAgent() {
        val cookies = VerificationCookies { "clearance=web" }
        val http = client(cookies)
        val req = Request.Builder().url(site)
            .header("Cookie", "settings=dark; clearance=plugin")
            .header("User-Agent", "Plugin").build()
        http.newCall(req).execute().use { res ->
            assertEquals("Plugin", res.request.header("User-Agent"))
        }
        cookies.allowOrigin(site)
        http.newCall(req).execute().use { res ->
            assertEquals("WebView", res.request.header("User-Agent"))
            assertEquals(
                "settings=dark; clearance=web",
                res.request.header("Cookie")
            )
        }
    }

    @Test
    fun intercept_skipsInvalidWebCookiesBeforeMerging() {
        val web = VerificationCookies {
            "clearance=invalid\u0000; other=invalid\r\n; valid=web"
        }
        web.allowOrigin(site)
        val req = Request.Builder().url(site)
            .header("Cookie", "clearance=plugin").build()
        client(web).newCall(req).execute().use { res ->
            assertEquals(
                "clearance=plugin; valid=web",
                res.request.header("Cookie")
            )
        }
    }

    @Test
    fun load_preservesPluginUserAgentWithoutWebViewCookies() =
        runBlocking {
            val cookies = VerificationCookies { null }
            cookies.allowOrigin(site)
            val pages = PageLoader({ "WebView" })
            val http = pages.newPluginClient(cookies).newBuilder()
                .addInterceptor { chain ->
                    cookies.intercept(chain, "WebView")
                }
                .addInterceptor { chain ->
                    val req = chain.request()
                    assertEquals("Plugin", req.header("User-Agent"))
                    response(req).build()
                }.build()
            val req = PluginMessage.Fetch(
                id = 1,
                url = site.toString(),
                method = "GET",
                headers = mapOf("User-Agent" to "Plugin"),
                body = null
            )
            val res = pages.load(req, http, HostCheck {}).getOrThrow()
            assertEquals(HTTP_OK, res.status)
        }

    @Test
    fun intercept_dropsCookiesAcrossOrigins() {
        val web = VerificationCookies { "clearance=web" }
        web.allowOrigin(site)
        val dst = "https://cdn.example.com/books/one"
        val http = client(web) { req ->
            if (req.url == site) {
                assertEquals("clearance=web", req.header("Cookie"))
                response(req).code(HTTP_MOVED_TEMP)
                    .header("Location", dst).build()
            } else {
                response(req).build()
            }
        }
        val req = send(http)
        assertEquals(dst, req.url.toString())
        assertNull(req.header("Cookie"))
    }

    @Test
    fun challengeFailure_usesAddressFromMitigationResponse() {
        val page = Page(
            HTTP_UNAVAILABLE,
            site.toString(),
            mapOf("Cf-Mitigated" to "challenge"),
            ""
        )
        val err = checkNotNull(page.challengeFailure())
            .toException(rules, VerificationCookies { null })
        assertEquals(site, (err as? ChallengeNeeded)?.url)
    }

    @Test
    fun toException_reportsRefusalAfterVerification() {
        val cookies = VerificationCookies { null }
        val msg = PluginMessage.Failure(
            "challenge",
            "Check browser",
            site.toString()
        )
        val first = msg.toException(rules, cookies) as ChallengeNeeded
        assertFalse(first.refused)
        first.onVerified()
        val next = msg.toException(rules, cookies) as ChallengeNeeded
        assertTrue(next.refused)
    }

    @Test
    fun toException_usesAddressFromHostError() {
        val json = Json { classDiscriminator = "type" }
        val msg = json.decodeFromString<PluginMessage>(
            """{
                "type": "error",
                "code": "challenge",
                "message": "Check browser",
                "url": "$site"
            }
            """.trimIndent()
        ) as PluginMessage.Failure
        val err = msg.toException(rules, VerificationCookies { null })
        assertEquals(site, (err as? ChallengeNeeded)?.url)
    }

    @Test
    fun toException_rejectsHttpAddress() {
        val url = site.newBuilder().scheme("http").build().toString()
        val msg =
            PluginMessage.Failure("challenge", "Check browser", url)
        val err = msg.toException(rules, VerificationCookies { null })
        assertTrue(err is SiteFailed)
    }

    private fun send(
        http: OkHttpClient,
        url: String = site.toString()
    ) = http.newCall(Request.Builder().url(url).build()).execute().use {
        it.request
    }

    private fun client(
        web: VerificationCookies,
        reply: (Request) -> Response = { response(it).build() }
    ): OkHttpClient = OkHttpClient.Builder().publicNetwork()
        .addInterceptor { web.intercept(it, "WebView") }
        .addInterceptor { reply(it.request()) }.build()

    private fun response(req: Request): Response.Builder =
        Response.Builder().request(req).protocol(Protocol.HTTP_1_1)
            .message("Test response").code(HTTP_OK).body(
                "".toResponseBody()
            )
}
