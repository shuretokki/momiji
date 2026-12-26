package io.github.shuretokki.sonnet.verify

import android.webkit.CookieManager
import java.util.concurrent.ConcurrentHashMap
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

private const val CLEARANCE_COOKIE = "cf_clearance="

internal fun String?.clearanceCookie(): String? = this?.split(';')
    ?.map { it.trim(' ', '\t') }
    ?.firstOrNull { it.startsWith(CLEARANCE_COOKIE) }
    ?.removePrefix(CLEARANCE_COOKIE)
    ?.takeIf { it.isNotEmpty() }

/**
 * Cookies that a person collected in a web view.
 *
 * @param account Sign-in that this plugin may use at its own site. Null
 *   shares only cookies from a browser check.
 */
internal class VerificationCookies(
    private val account: SiteAccount? = null,
    private val readWebCookies: (HttpUrl) -> String? = {
        CookieManager.getInstance().getCookie(it.toString())
    }
) {
    private val verifiedOrigins = ConcurrentHashMap.newKeySet<HttpUrl>()

    fun allowOrigin(url: HttpUrl) {
        val _ = verifiedOrigins.add(url.origin())
    }

    fun isVerified(url: HttpUrl) = url.origin() in verifiedOrigins

    /** Name a profile that must run a browser check for [url]. */
    fun profileFor(url: HttpUrl) =
        account?.takeIf { it.owns(url) }?.profile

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
