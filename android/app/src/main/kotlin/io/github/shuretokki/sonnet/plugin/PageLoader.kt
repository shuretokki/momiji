package io.github.shuretokki.sonnet.plugin

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runInterruptible
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

private const val PAGE_TIMEOUT_SEC = 25L

private class MemoryCookies : CookieJar {
    private val saved = ConcurrentHashMap<String, List<Cookie>>()

    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        saved[url.host].orEmpty().filter { it.matches(url) }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val names = cookies.map { it.name }.toSet()
        val kept =
            saved[url.host].orEmpty().filter { it.name !in names }
        saved[url.host] = kept + cookies
    }
}

/**
 * Load web pages for plugins.
 *
 * @param userAgent Browser name that sites receive.
 * @param io Dispatcher for blocking network calls.
 */
class PageLoader(
    private val userAgent: String,
    private val io: CoroutineDispatcher
) {
    private val client =
        OkHttpClient
            .Builder()
            .callTimeout(PAGE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .cookieJar(MemoryCookies())
            .build()

    /**
     * Load one page.
     *
     * @param request Page that a plugin asks for.
     * @return The page, or a failure when the address is invalid or the
     *   network fails.
     */
    suspend fun load(request: PluginMessage.Fetch): Result<Page> =
        runInterruptible(io) {
            runCatching { client.newCall(build(request)).execute() }
                .mapCatching { response ->
                    response.use {
                        Page(
                            it.code,
                            it.request.url.toString(),
                            it.headers.toMap(),
                            it.body.string()
                        )
                    }
                }
        }

    private fun build(request: PluginMessage.Fetch): Request {
        val builder =
            Request
                .Builder()
                .url(request.url)
                .header("User-Agent", userAgent)
        request.headers.forEach { (name, text) ->
            builder.header(name, text)
        }
        val body = request.body?.toByteArray()?.toRequestBody()
        return builder.method(request.method, body).build()
    }
}
