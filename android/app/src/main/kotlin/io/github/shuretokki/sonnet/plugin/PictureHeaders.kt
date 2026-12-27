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

/**
 * Use default picture headers if a plugin lookup fails or times out.
 *
 * Caller cancellation still stops this operation.
 *
 * @param fallback Headers and cookie scope for a failed lookup.
 * @param lookup Operation to read plugin headers and cookie scope.
 * @return Headers and cookie scope from lookup on success, or fallback.
 */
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
