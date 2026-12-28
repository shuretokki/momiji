package io.github.shuretokki.momiji.plugin

import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal class CallHosts(private val rules: HostRules) {
    private val unknown = ConcurrentHashMap.newKeySet<String>()
    private val site = rules.site.text.toHttpUrlOrNull()

    val check = HostCheck { url ->
        if (!allows(url)) throw IOException("Blocked plugin host")
    }

    /**
     * Check a request address and remember hosts that need approval.
     *
     * @param address Absolute HTTP or HTTPS address to check.
     * @return True if this address parses and its host is allowed.
     */
    fun allows(address: String): Boolean =
        address.toHttpUrlOrNull()?.let(::allows) ?: false

    /**
     * Resolve an image against a plugin's site and check its host.
     *
     * Records hosts that need approval before this call can succeed.
     *
     * @param address Absolute or relative address, or null if absent.
     * @return Allowed absolute address, or null if missing, unusable
     *     or blocked.
     */
    fun image(address: String?): String? {
        if (address.isNullOrBlank()) return null
        val url = address.toHttpUrlOrNull() ?: site?.resolve(address)
        return url?.takeIf(::allows)?.toString()
    }

    private fun allows(url: HttpUrl): Boolean {
        val state = rules.check(url)
        if (state == HostAccess.Unknown) {
            val _ = unknown.add(checkNotNull(url.topPrivateDomain()))
        }
        return state == HostAccess.Allowed
    }

    /**
     * Stop this call if any encountered hosts still need a decision.
     *
     * @throws HostApprovalNeeded With undecided hosts from this call.
     */
    fun requireApproval() {
        if (unknown.isNotEmpty()) {
            throw HostApprovalNeeded(unknown.toSet())
        }
    }
}
