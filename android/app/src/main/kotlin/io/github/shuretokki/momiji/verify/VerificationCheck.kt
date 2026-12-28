package io.github.shuretokki.momiji.verify

import androidx.compose.runtime.Stable
import kotlinx.coroutines.delay

@Stable
internal class VerificationCheck {
    private var readCookies: () -> String? = { null }
    private var initialClearance: String? = null
    private var finished = false

    /**
     * Capture a baseline before loading a site that asks for a check.
     *
     * @param readCookies Reads site cookies, or null when absent.
     */
    fun watch(readCookies: () -> String?) {
        initialClearance = readCookies().clearanceCookie()
        this.readCookies = readCookies
    }

    /**
     * Check periodically for a new verification cookie until finished.
     *
     * Call [watch] to set a baseline before loading a check page.
     *
     * @param onDone Action when this check detects a new cookie.
     */
    suspend fun poll(onDone: () -> Unit) {
        while (!finished) {
            delay(COOKIE_POLL_MS)
            inspect(onDone)
        }
    }

    /**
     * Check for a verification result once, such as after a page load.
     *
     * @param onDone Action when this check detects a new cookie.
     */
    fun inspect(onDone: () -> Unit) {
        if (finished) return
        val now = readCookies().clearanceCookie()
        if (now != null && now != initialClearance) finish(onDone)
    }

    /**
     * Stop checking for a result and run a completion action once.
     *
     * @param action Action to run only on first completion.
     */
    fun finish(action: () -> Unit) {
        if (finished) return
        finished = true
        action()
    }
}

private const val COOKIE_POLL_MS = 500L
