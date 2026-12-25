package io.github.shuretokki.sonnet.verify

import android.webkit.CookieManager
import java.util.concurrent.ConcurrentHashMap
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

private const val CLEARANCE_COOKIE = "cf_clearance="

internal class VerificationCookies(
    private val readWebCookies: (HttpUrl) -> String? = {
        CookieManager.getInstance().getCookie(it.toString())
    }
) {
    private val verifiedOrigins = ConcurrentHashMap.newKeySet<HttpUrl>()

    fun allowOrigin(url: HttpUrl) {
        val _ = verifiedOrigins.add(url.origin())
    }

    fun isVerified(url: HttpUrl) = url.origin() in verifiedOrigins

    fun intercept(
        chain: Interceptor.Chain,
        webViewUserAgent: String
    ): Response {
        val req = chain.request()
        val verified = isVerified(req.url)
        val web = readWebCookies(req.url)
            ?.takeIf { verified || CLEARANCE_COOKIE in it }?.split(';')
            ?.map { it.trim(' ', '\t') }
            ?.filter { part ->
                part.isNotEmpty() && part.all {
                    it == '\t' || it in ' '..'~'
                }
            }?.takeIf { it.isNotEmpty() }
            ?: return chain.proceed(req)
        val names = web.map { it.substringBefore('=') }
        val own = req.header("Cookie").orEmpty().split(';')
            .map(String::trim)
            .filter {
                val name = it.substringBefore('=')
                name.isNotEmpty() && name !in names
            }
        val hop = req.newBuilder()
            .header("User-Agent", webViewUserAgent)
            .header("Cookie", (own + web).joinToString("; "))
            .build()
        return chain.proceed(hop)
    }
}

private fun HttpUrl.origin() = checkNotNull(resolve("/"))
