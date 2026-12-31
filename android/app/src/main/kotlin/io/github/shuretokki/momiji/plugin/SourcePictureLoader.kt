package io.github.shuretokki.momiji.plugin

import coil3.annotation.ExperimentalCoilApi
import coil3.intercept.Interceptor
import coil3.network.NetworkClient
import coil3.network.NetworkFetcher
import coil3.network.NetworkRequest
import coil3.network.NetworkResponse
import coil3.network.okhttp.asNetworkClient
import coil3.request.ErrorResult
import coil3.request.ImageResult
import java.io.IOException
import java.net.URLDecoder
import kotlin.io.encoding.Base64
import okhttp3.Call
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor.Chain
import okhttp3.OkHttpClient
import okhttp3.Response

internal class SourcePictureLoader(
    http: OkHttpClient,
    private val browserAgent: () -> String,
    private val sources: Sources,
    private val rules: suspend (SourceKey) -> HostRules
) : Interceptor {
    private val fallbackHeaders by lazy {
        PictureHeaders(
            safePictureHeaders(emptyMap(), browserAgent()),
            null
        )
    }
    private val client = http.newBuilder()
        .addInterceptor { pictureHop(it, fallbackHeaders) }.build()

    @OptIn(ExperimentalCoilApi::class)
    override suspend fun intercept(
        chain: Interceptor.Chain
    ): ImageResult {
        val req = chain.request
        val picture = req.data as? SourcePicture
            ?: return chain.proceed()
        val res = load(chain, picture)
        val spare = picture.spare
        return if (res is ErrorResult && spare != null) {
            load(chain, SourcePicture(spare, picture.key))
        } else {
            res
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    private suspend fun load(
        chain: Interceptor.Chain,
        picture: SourcePicture
    ): ImageResult {
        val req = chain.request
        val addr = picture.address
        val key = picture.cacheKey()
        val next = req.newBuilder()
            .memoryCacheKey(req.memoryCacheKey ?: key)
            .diskCacheKey(key)
        if (req.memoryCacheKey != null) {
            val _ = next.memoryCacheKeyExtra("picture", key)
                .memoryCacheKeyExtra("size", chain.size.toString())
        }
        if (addr.toHttpUrlOrNull() != null) {
            val _ = next.data(addr).fetcherFactory(
                NetworkFetcher.Factory(
                    networkClient = { pictureClient(picture.key) }
                )
            )
        } else {
            val _ = next.data(decodeInlinePicture(addr))
        }
        return chain.withRequest(next.build()).proceed()
    }

    @OptIn(ExperimentalCoilApi::class)
    private fun pictureClient(key: SourceKey): NetworkClient =
        object : NetworkClient {
            override suspend fun <T> executeRequest(
                request: NetworkRequest,
                block: suspend (NetworkResponse) -> T
            ): T {
                val hosts = rules(key)
                val guard = HostCheck { checkPictureHost(it, hosts) }
                val url = request.url.toHttpUrlOrNull()
                    ?: throw IOException("Invalid picture address")
                guard.check(url)
                val scope = when (hosts.check(url)) {
                    HostAccess.Allowed -> pictureHeaders(key)
                    else -> fallbackHeaders
                }
                val calls = Call.Factory { req ->
                    val pic = req.newBuilder()
                        .tag(HostCheck::class.java, guard)
                        .tag(HostRules::class.java, hosts)
                        .tag(PictureHeaders::class.java, scope).build()
                    client.newCall(pic)
                }
                return calls.asNetworkClient().executeRequest(
                    request,
                    block
                )
            }
        }

    private suspend fun pictureHeaders(key: SourceKey): PictureHeaders =
        pictureHeadersOrFallback(fallbackHeaders) {
            sources.use(key) {
                PictureHeaders(
                    safePictureHeaders(
                        it.pictureHeaders(),
                        browserAgent()
                    ),
                    it.cookies
                )
            }
        }
}

private fun pictureHop(
    chain: Chain,
    fallbackHeaders: PictureHeaders
): Response {
    val req = chain.request()
    val hosts = checkNotNull(req.tag(HostRules::class.java))
    val scope = if (hosts.check(req.url) == HostAccess.Allowed) {
        checkNotNull(req.tag(PictureHeaders::class.java))
    } else {
        fallbackHeaders
    }
    val same = req.url.sameOrigin(chain.call().request().url)
    val b = req.newBuilder()
    for ((name, value) in pictureHopHeaders(scope.headers, same)) {
        val _ = b.header(name, value)
    }
    val hop = b.build()
    val res = if (same && scope.cookies != null) {
        scope.cookies.intercept(
            object : Chain by chain {
                override fun request() = hop
            },
            checkNotNull(scope.headers["User-Agent"])
        )
    } else {
        chain.proceed(hop)
    }
    // restore this request before redirect handling copies its headers.
    return res.newBuilder().request(req).build()
}

private val redirectHeaders = setOf("user-agent", "referer")

/**
 * Limit which image headers can cross into a different origin.
 *
 * @param headers Candidate headers for this step of a picture request.
 * @param sameOrigin Whether this step shares its initial URL's origin.
 * @return All headers on a matching origin, or only User-Agent and
 *     Referer entries if present on a different origin.
 */
internal fun pictureHopHeaders(headers: Headers, sameOrigin: Boolean) =
    headers.filter { (name, _) ->
        sameOrigin || name.lowercase() in redirectHeaders
    }

private val blockedHeaders = setOf(
    "host", "cookie", "cookie2", "authorization", "connection",
    "keep-alive", "proxy-authorization", "proxy-authenticate",
    "proxy-connection", "te", "trailer", "transfer-encoding", "upgrade",
    "content-length"
)
private val headerText = Regex("[\t -~]*")
private val headerName = Regex("[!#$%&'*+.^_`|~0-9A-Za-z-]+")

/**
 * Drop unsafe or malformed headers before requesting an image.
 *
 * @param headers Plugin headers, empty if it supplies none.
 * @param browserAgent Default User-Agent when no valid override exists.
 * @return Allowed headers, including a User-Agent.
 */
internal fun safePictureHeaders(
    headers: Map<String, String>,
    browserAgent: String
): Headers {
    val blocked = blockedHeaders + headers.entries
        .filter { it.key.equals("Connection", ignoreCase = true) }
        .flatMap { it.value.split(',') }.map { it.trim().lowercase() }
    val safe = Headers.Builder().set("User-Agent", browserAgent)
    for ((name, value) in headers) {
        if (name.lowercase() !in blocked && headerName.matches(name) &&
            headerText.matches(value)
        ) {
            val _ = safe.set(name, value)
        }
    }
    return safe.build()
}

private const val INLINE_PICTURE_LIMIT_BYTES = 200_000
private const val PERCENT_ESCAPE_CHARS = 3

/**
 * Decode a bounded inline image without a network request.
 *
 * @param address Image data URL with a base64 or percent-encoded body.
 * @return Image bytes smaller than [INLINE_PICTURE_LIMIT_BYTES].
 * @throws IllegalArgumentException If this address or payload is
 *     invalid or exceeds its size limit.
 */
internal fun decodeInlinePicture(address: String): ByteArray {
    val meta = address.substringBefore(',').lowercase()
    val body = address.substringAfter(',', "")
    require(meta.startsWith("data:image/") && body.isNotEmpty())
    val cap = INLINE_PICTURE_LIMIT_BYTES * PERCENT_ESCAPE_CHARS
    require(body.length < cap)
    val bytes = if (meta.endsWith(";base64")) {
        Base64.decode(body)
    } else {
        URLDecoder.decode(body.replace("+", "%2B"), "ISO-8859-1")
            .toByteArray(Charsets.ISO_8859_1)
    }
    require(bytes.size < INLINE_PICTURE_LIMIT_BYTES)
    return bytes
}

/**
 * Allow HTTPS image requests unless their host is denied.
 *
 * An undecided host can serve pictures with fallback headers.
 *
 * @param url Picture address or redirect destination.
 * @param rules Host permissions for this picture's source.
 * @throws IOException If this URL uses HTTP or its host is denied.
 */
internal fun checkPictureHost(url: HttpUrl, rules: HostRules) {
    if (!url.isHttps) throw IOException("Expected HTTPS")
    if (rules.check(url) == HostAccess.Denied) {
        throw IOException("Blocked picture host")
    }
}
