package io.github.shuretokki.momiji.plugin

import io.github.shuretokki.momiji.verify.VerificationCookies
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/**
 * Load plugin pages with shared limits and separate cookie stores.
 *
 * Call [userAgent] on a background thread, because Android loads
 * WebView to answer.
 *
 * @param userAgent Browser User-Agent string that sites receive.
 * @param io Dispatcher for blocking network calls.
 */
class PageLoader(
    private val userAgent: () -> String,
    private val io: CoroutineDispatcher = Dispatchers.IO
) {
    private val sites = SiteRequests(System::currentTimeMillis)
    private val client =
        OkHttpClient
            .Builder()
            .publicNetwork()
            .callTimeout(PAGE_TIMEOUT_SEC, TimeUnit.SECONDS)
            .build()

    /**
     * Make a client whose in-memory cookies belong to one plugin.
     *
     * @param cookies Verification and sign-in cookies for this plugin.
     * @return Client with public network rules and a fresh cookie jar.
     */
    internal fun newPluginClient(
        cookies: VerificationCookies = VerificationCookies()
    ): OkHttpClient = client.newBuilder().cookieJar(MemoryCookies())
        .addNetworkInterceptor { cookies.intercept(it, userAgent()) }
        .build()

    /**
     * Fetch a page within request limits and record site retry delays.
     *
     * @param request Page address, method, headers and optional body.
     * @param client Plugin client that applies page and host checks.
     * @param check Permission check for this address and its redirects.
     * @return Page with HTTP status and body but without Set-Cookie
     *     headers, or a failure for invalid requests or I/O errors.
     */
    internal suspend fun load(
        request: PluginMessage.Fetch,
        client: OkHttpClient,
        check: HostCheck
    ): Result<Page> = try {
        val host = request.url.toHttpUrlOrNull()?.host.orEmpty()
        val page = sites.run(host) {
            runInterruptible(io) {
                client.newCall(build(request, check)).execute()
                    .use(::read)
            }
        }
        Result.success(page)
    } catch (e: IOException) {
        Result.failure(e)
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    }

    private fun build(
        request: PluginMessage.Fetch,
        check: HostCheck
    ): Request {
        val builder =
            Request
                .Builder()
                .url(request.url)
                .tag(HostCheck::class.java, check)
                .header("User-Agent", userAgent())
        request.headers.forEach { (name, text) ->
            val _ = builder.header(name, text)
        }
        val body = request.body?.toByteArray()?.toRequestBody()
        return builder.method(request.method, body).build()
    }

    private fun read(res: Response): Page {
        sites.remember(res.request.url.host, res.code, res.headers)
        val body = res.body
        if (body.contentLength() > MAX_PAGE_BYTES ||
            body.source().request(MAX_PAGE_BYTES + 1)
        ) {
            throw IOException("Page is too large")
        }
        return Page(
            res.code,
            res.request.url.toString(),
            res.headers.newBuilder().removeAll("Set-Cookie")
                .build().toMap(),
            body.string()
        )
    }
}

private const val PAGE_TIMEOUT_SEC = 25L
private const val MAX_PAGE_BYTES = 10_000_000L

private class MemoryCookies : CookieJar {
    private val saved = ConcurrentHashMap<String, List<Cookie>>()

    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        saved[url.host].orEmpty().filter { it.matches(url) }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val names = cookies.map { it.name }.toSet()
        val _ = saved.compute(url.host) { _, old ->
            old.orEmpty().filter { it.name !in names } + cookies
        }
    }
}
