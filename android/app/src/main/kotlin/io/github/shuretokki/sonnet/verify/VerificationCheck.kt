package io.github.shuretokki.sonnet.verify

import androidx.compose.runtime.Stable
import kotlinx.coroutines.delay

private const val COOKIE_POLL_MS = 500L

@Stable
internal class VerificationCheck {
    private var readCookies: () -> String? = { null }
    private var initialClearance: String? = null
    private var finished = false

    fun watch(readCookies: () -> String?) {
        initialClearance = readCookies().clearanceCookie()
        this.readCookies = readCookies
    }

    fun inspect(onDone: () -> Unit) {
        if (finished) return
        val now = readCookies().clearanceCookie()
        if (now != null && now != initialClearance) finish(onDone)
    }

    suspend fun poll(onDone: () -> Unit) {
        while (!finished) {
            delay(COOKIE_POLL_MS)
            inspect(onDone)
        }
    }

    fun finish(action: () -> Unit) {
        if (finished) return
        finished = true
        action()
    }
}
