package io.github.shuretokki.sonnet.verify

import io.github.shuretokki.sonnet.plugin.isIpLiteral
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal fun parseVerificationUrl(address: String): HttpUrl? =
    address.toHttpUrlOrNull()?.takeIf {
        it.isHttps && !it.isIpLiteral() &&
            it.topPrivateDomain() != null &&
            it.username.isEmpty() && it.password.isEmpty()
    }

internal fun HttpUrl.verificationDestination(
    address: String
): HttpUrl? = parseVerificationUrl(address)?.takeIf {
    it.host == "challenges.cloudflare.com" ||
        it.topPrivateDomain() == topPrivateDomain()
}
