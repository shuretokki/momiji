package io.github.shuretokki.sonnet.verify

import android.webkit.CookieManager
import java.util.concurrent.ConcurrentHashMap
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Access cookies from a person's browser check or site sign-in.
 *
 * @param account Sign-in that this plugin may use at its own site,
 *     or null to use shared browser storage only.
 * @param readWebCookies Read shared browser cookies for an address.
 *     Returns null when no cookies are available.
 */
internal class VerificationCookies(
    private val account: SiteAccount? = null,
    private val readWebCookies: (HttpUrl) -> String? = {
        CookieManager.getInstance().getCookie(it.toString())
    }
) {
    private val verifiedOrigins = ConcurrentHashMap.newKeySet<HttpUrl>()

    /**
     * Record an origin that can use its browser session cookies.
     *
     * @param url Address supplying an origin's scheme, host, and port.
     */
    fun allowOrigin(url: HttpUrl) {
        val _ = verifiedOrigins.add(url.origin())
    }

    /**
     * Check whether a request belongs to a recorded browser origin.
     *
     * @param url Address to check by scheme, host, and port.
     * @return True if [allowOrigin] recorded this origin.
     */
    fun isVerified(url: HttpUrl) = url.origin() in verifiedOrigins

    /**
     * Name a profile that must run a browser check for [url].
     *
     * @param url Address that needs a browser check.
     * @return Sign-in profile for this site, or null to use shared
     *     browser storage.
     */
    fun profileFor(url: HttpUrl) =
        account?.takeIf { it.owns(url) }?.profile

    /**
     * Make a request with any browser cookies allowed for its site.
     *
     * Keep existing request cookies unless a browser cookie replaces
     * one with a matching name.
     *
     * @param chain Request and remaining interceptors for this call.
     * @param webViewUserAgent User agent to send with browser cookies.
     * @return Response from this call.
     * @throws java.io.IOException If this call fails with an I/O error.
     */
    fun intercept(
        chain: Interceptor.Chain,
        webViewUserAgent: String
    ): Response {
        val req = chain.request()
        val own = account?.takeIf { it.owns(req.url) }
        val all = own != null || isVerified(req.url)
        val web = (own?.readCookies ?: readWebCookies)(req.url)
            ?.split(';')
            ?.map { it.trim(' ', '\t') }
            ?.filter { part ->
                (all || part.startsWith(CLEARANCE_COOKIE)) &&
                    part.isNotEmpty() &&
                    part.all { it == '\t' || it in ' '..'~' }
            }?.takeIf { it.isNotEmpty() }
            ?: return chain.proceed(req)
        val names = web.map { it.substringBefore('=') }
        val sent = req.header("Cookie").orEmpty().split(';')
            .map(String::trim)
            .filter {
                val name = it.substringBefore('=')
                name.isNotEmpty() && name !in names
            }
        val hop = req.newBuilder()
            .header("User-Agent", webViewUserAgent)
            .header("Cookie", (sent + web).joinToString("; "))
            .build()
        return chain.proceed(hop)
    }
}

private fun HttpUrl.origin() = checkNotNull(resolve("/"))

/**
 * Read a browser's clearance cookie from a cookie header.
 *
 * @return Its value, or null for a missing header or an absent or
 *     empty clearance cookie.
 */
internal fun String?.clearanceCookie(): String? = this?.split(';')
    ?.map { it.trim(' ', '\t') }
    ?.firstOrNull { it.startsWith(CLEARANCE_COOKIE) }
    ?.removePrefix(CLEARANCE_COOKIE)
    ?.takeIf { it.isNotEmpty() }

private const val CLEARANCE_COOKIE = "cf_clearance="
