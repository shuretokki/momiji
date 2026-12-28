package io.github.shuretokki.momiji.plugin

import io.github.shuretokki.momiji.verify.isIpLiteral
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

/**
 * Compare origins before forwarding request credentials.
 *
 * @param other URL to compare with this request address.
 * @return True when scheme, host and effective port all match.
 */
internal fun HttpUrl.sameOrigin(other: HttpUrl): Boolean =
    host == other.host && port == other.port && scheme == other.scheme

private const val MAX_REDIRECTS = 20
private const val TEMPORARY_REDIRECT = 307
private const val PERMANENT_REDIRECT = 308
private const val OCTET_MASK = 0xff

// see https://www.iana.org/assignments/iana-ipv4-special-registry
// and https://www.iana.org/assignments/iana-ipv6-special-registry
private val blockedPrefixes = listOf(
    "0.0.0.0/8", "100.64.0.0/10", "192.0.0.0/24", "192.0.2.0/24",
    "192.88.99.0/24", "198.18.0.0/15", "198.51.100.0/24",
    "203.0.113.0/24", "240.0.0.0/4",
    "100::/64", "2001:db8::/32", "fc00::/7"
).map(::AddressPrefix)

private val ipv4EmbeddingPrefixes = listOf(
    "::/96",
    "64:ff9b::/96",
    "2002::/16"
).map(::AddressPrefix)

internal class PublicDns(private val upstream: Dns = Dns.SYSTEM) : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        upstream.lookup(hostname).filter(::isPublic).ifEmpty {
            throw UnknownHostException("No public address: $hostname")
        }

    private fun isPublic(ip: InetAddress): Boolean =
        !ip.isAnyLocalAddress && !ip.isLoopbackAddress &&
            !ip.isLinkLocalAddress && !ip.isSiteLocalAddress &&
            !ip.isMulticastAddress && isPublicRange(ip.address)

    private fun isPublicRange(addr: ByteArray): Boolean {
        val match = ipv4EmbeddingPrefixes.firstOrNull {
            it.matches(addr)
        }
        val ipv4 = match?.prefixBytes?.let { i ->
            val end = i + Int.SIZE_BYTES
            InetAddress.getByAddress(addr.copyOfRange(i, end))
        }
        return blockedPrefixes.none { it.matches(addr) } &&
            (ipv4 == null || isPublic(ipv4))
    }
}

private class AddressPrefix(cidr: String) {
    private val network =
        InetAddress.getByName(cidr.substringBefore('/')).address
    private val bits = cidr.substringAfter('/').toInt()
    val prefixBytes = bits / Byte.SIZE_BITS
    private val tailBits = bits % Byte.SIZE_BITS

    fun matches(addr: ByteArray): Boolean {
        if (addr.size != network.size) return false
        val i = prefixBytes
        val diff = if (tailBits == 0) {
            0
        } else {
            addr[i].toInt() xor network[i].toInt()
        }
        return (0 until prefixBytes).all { addr[it] == network[it] } &&
            (diff and OCTET_MASK) shr (Byte.SIZE_BITS - tailBits) == 0
    }
}
