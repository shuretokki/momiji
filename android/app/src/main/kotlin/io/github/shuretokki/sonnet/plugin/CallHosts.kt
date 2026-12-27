package io.github.shuretokki.sonnet.plugin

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

    fun allows(address: String): Boolean =
        address.toHttpUrlOrNull()?.let(::allows) ?: false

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

    fun requireApproval() {
        if (unknown.isNotEmpty()) {
            throw HostApprovalNeeded(unknown.toSet())
        }
    }
}
