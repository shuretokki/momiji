package io.github.shuretokki.sonnet.verify

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun parseVerificationUrl(address: String): HttpUrl? =
    address.toHttpUrlOrNull()?.takeIf {
        it.isHttps && !it.isIpLiteral() &&
            it.topPrivateDomain() != null &&
            it.username.isEmpty() && it.password.isEmpty()
    }

/**
 * Check where a page may take a person.
 *
 * @param address Next page.
 * @param signingIn Whether this page is for signing in, which often
 *   continues on another company's site.
 * @return Next page, or null when it must not open.
 */
internal fun HttpUrl.verificationDestination(
    address: String,
    signingIn: Boolean = false
): HttpUrl? = parseVerificationUrl(address)?.takeIf {
    signingIn ||
        it.host == "challenges.cloudflare.com" ||
        it.topPrivateDomain() == topPrivateDomain()
}

private val numericHost = Regex("[0-9.]+")

internal fun HttpUrl.isIpLiteral(): Boolean =
    ':' in host || numericHost.matches(host)
