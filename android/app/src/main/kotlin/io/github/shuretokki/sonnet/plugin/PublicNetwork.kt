package io.github.shuretokki.sonnet.plugin

import java.net.InetAddress
import java.net.ProtocolException
import java.net.Proxy
import java.net.UnknownHostException
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

private const val MAX_REDIRECTS = 20
private const val TEMPORARY_REDIRECT = 307
private const val PERMANENT_REDIRECT = 308
private const val CGNAT_FIRST_OCTET = 100
private const val CGNAT_MASK = 0xc0
private const val CGNAT_PREFIX = 0x40
private const val IPV6_UNIQUE_LOCAL_MASK = 0xfe
private const val IPV6_UNIQUE_LOCAL_PREFIX = 0xfc
private val numericHost = Regex("[0-9.]+")

internal fun HttpUrl.isIpLiteral(): Boolean =
    ':' in host || numericHost.matches(host)

internal class PublicDns(private val upstream: Dns = Dns.SYSTEM) : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        upstream.lookup(hostname).filter(::isPublic).ifEmpty {
            throw UnknownHostException("No public address: $hostname")
        }

    private fun isPublic(ip: InetAddress): Boolean =
        !ip.isAnyLocalAddress && !ip.isLoopbackAddress &&
            !ip.isLinkLocalAddress && !ip.isSiteLocalAddress &&
            !ip.isMulticastAddress && !isLocalRange(ip.address)

    private fun isLocalRange(addr: ByteArray): Boolean =
        if (addr.size == Int.SIZE_BYTES) {
            addr[0].toInt() == CGNAT_FIRST_OCTET &&
                addr[1].toInt() and CGNAT_MASK == CGNAT_PREFIX
        } else {
            addr[0].toInt() and IPV6_UNIQUE_LOCAL_MASK ==
                IPV6_UNIQUE_LOCAL_PREFIX
        }
}

/**
 * Require direct connections to public addresses obtained from DNS.
 *
 * Check each redirect destination before opening a connection.
 *
 * @return This builder enforces these restrictions.
 */
fun OkHttpClient.Builder.publicNetwork(): OkHttpClient.Builder =
    dns(PublicDns()).proxy(Proxy.NO_PROXY).followRedirects(false)
        .addInterceptor(::followPublicRedirects)

internal class HostCheck(val check: (HttpUrl) -> Unit)

private fun followPublicRedirects(chain: Interceptor.Chain): Response {
    var req = chain.request().newBuilder().removeHeader("Host").build()
    repeat(MAX_REDIRECTS + 1) { hop ->
        if (req.url.isIpLiteral()) {
            throw UnknownHostException("IP address hosts are blocked")
        }
        req.tag(HostCheck::class.java)?.check?.invoke(req.url)
        val res = chain.proceed(req)
        val next = redirect(res) ?: return res
        res.close()
        if (hop == MAX_REDIRECTS) {
            throw ProtocolException("Too many redirects")
        }
        req = next
    }
    error("Redirect limit reached")
}

private fun redirect(res: Response): Request? {
    val req = res.request
    val url = res.takeIf { it.isRedirect }?.header("Location")
        ?.let(req.url::resolve) ?: return null
    val next = req.newBuilder().url(url).removeHeader("Host")
    if (!req.url.sameOrigin(url)) {
        val _ = next.removeHeader("Authorization")
        val _ = next.removeHeader("Cookie")
    }
    val keep = res.code == TEMPORARY_REDIRECT ||
        res.code == PERMANENT_REDIRECT
    if (!keep && req.method != "HEAD" && req.method != "GET") {
        val _ = next.method("GET", null)
            .removeHeader("Transfer-Encoding")
            .removeHeader("Content-Length")
            .removeHeader("Content-Type")
    }
    return next.build()
}

private fun HttpUrl.sameOrigin(other: HttpUrl): Boolean =
    host == other.host && port == other.port && scheme == other.scheme
