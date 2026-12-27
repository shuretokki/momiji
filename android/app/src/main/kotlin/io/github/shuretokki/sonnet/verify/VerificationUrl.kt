package io.github.shuretokki.sonnet.verify

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Accept only HTTPS addresses on registered domains for verification.
 *
 * @param address Absolute address to validate.
 * @return HTTPS address, or null for an invalid address, an IP host,
 *     a missing registered domain, or embedded credentials.
 */
internal fun parseVerificationUrl(address: String): HttpUrl? =
    address.toHttpUrlOrNull()?.takeIf {
        it.isHttps && !it.isIpLiteral() &&
            it.topPrivateDomain() != null &&
            it.username.isEmpty() && it.password.isEmpty()
    }

/**
 * Check where a verification page may take a person.
 *
 * @param address Absolute address of a proposed next page.
 * @param signingIn Whether this page is for signing in, which often
 *     continues on another company's site.
 * @return Validated HTTPS address, or null for an invalid or
 *     disallowed destination.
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

/**
 * Flag numeric hosts that need to be excluded from site checks.
 *
 * @return True for an IPv6 host or a host of digits and dots only.
 */
internal fun HttpUrl.isIpLiteral(): Boolean =
    ':' in host || numericHost.matches(host)
