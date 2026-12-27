package io.github.shuretokki.sonnet.plugin

import java.io.IOException
import java.net.HttpURLConnection.HTTP_UNAVAILABLE
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit.SECONDS
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.Headers

/**
 * Keep requests to each site few, and pause when a site asks.
 *
 * @param nowMs Clock in epoch milliseconds for retry dates and delays.
 */
internal class SiteRequests(private val nowMs: () -> Long) {
    private val slots = ConcurrentHashMap<String, Semaphore>()
    private val until = ConcurrentHashMap<String, Long>()

    /**
     * Limit concurrent requests per host and honor short retry delays.
     *
     * @param host Hostname whose request slots and pause apply.
     * @param send Request to run after a slot and time are available.
     * @return Value from this request.
     * @throws SiteWaiting If this host asks for too long a pause.
     */
    suspend fun <T> run(host: String, send: suspend () -> T): T {
        val _ = waitMs(host)
        return slots.computeIfAbsent(host) {
            Semaphore(REQUESTS_PER_SITE)
        }.withPermit {
            var wait = waitMs(host)
            while (wait > 0) {
                delay(wait)
                wait = waitMs(host)
            }
            currentCoroutineContext().ensureActive()
            send()
        }
    }

    /**
     * Extend a host's pause after a rate limit or unavailable response.
     *
     * Ignores missing, expired or invalid retry dates or delays.
     *
     * @param host Hostname that returned this response.
     * @param code HTTP status returned by this host.
     * @param headers Response headers with an optional Retry-After.
     */
    fun remember(host: String, code: Int, headers: Headers) {
        if (code != TOO_MANY_REQUESTS &&
            code != HTTP_UNAVAILABLE
        ) {
            return
        }
        val text = headers[RETRY_AFTER].orEmpty()
        val now = nowMs()
        val wait = if (text.isNotEmpty() &&
            text.all { it in '0'..'9' }
        ) {
            val n = text.trimStart('0').ifEmpty { "0" }
                .toLongOrNull() // sec
            SECONDS.toMillis(n ?: Long.MAX_VALUE)
        } else {
            headers.getDate(RETRY_AFTER)?.time?.minus(now) ?: 0
        }
        if (wait > 0) {
            val _ = until.merge(
                host,
                now + wait.coerceAtMost(MAX_WAIT_MS),
                ::maxOf
            )
        }
    }

    private fun waitMs(host: String): Long {
        val wait = (until[host] ?: 0) - nowMs()
        if (wait >= QUEUE_LIMIT_MS) {
            throw SiteWaiting(host)
        }
        return wait
    }
}

internal const val RETRY_AFTER = "Retry-After"
private const val TOO_MANY_REQUESTS = 429
private const val MAX_WAIT_MS = 3_600_000L
private const val QUEUE_LIMIT_MS = 5_000L
private const val REQUESTS_PER_SITE = 2

/**
 * Report a site pause too long to wait for in this request.
 *
 * @param host Hostname that asked clients to pause.
 */
internal class SiteWaiting(host: String) :
    IOException("$host asked us to wait")
