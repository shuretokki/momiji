package io.github.shuretokki.sonnet.plugin

import io.github.shuretokki.sonnet.verify.VerificationCookies
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Headers

private const val PICTURE_HEADERS_TIMEOUT_MS = 5_000L

internal data class PictureHeaders(
    val headers: Headers,
    val cookies: VerificationCookies?
)

internal suspend fun pictureHeadersOrFallback(
    fallback: PictureHeaders,
    lookup: suspend () -> PictureHeaders
): PictureHeaders = try {
    withTimeoutOrNull(PICTURE_HEADERS_TIMEOUT_MS) {
        lookup()
    } ?: fallback
} catch (err: CancellationException) {
    throw err
} catch (_: Exception) {
    fallback
}
