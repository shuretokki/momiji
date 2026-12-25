package io.github.shuretokki.sonnet.plugin

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Serializable
data class HostRules(
    val site: String,
    val allowed: Set<String> = emptySet(),
    val denied: Set<String> = emptySet()
) {
    fun check(url: HttpUrl): HostAccess {
        val base = url.takeUnless { it.isIpLiteral() }
            ?.topPrivateDomain()
        return when {
            base == null || base in denied -> HostAccess.Denied

            base in allowed ||
                base == site.toHttpUrlOrNull()?.topPrivateDomain() ->
                HostAccess.Allowed

            else -> HostAccess.Unknown
        }
    }

    /** Remember a person's answer about one site. */
    fun answered(host: String, allow: Boolean): HostRules {
        val name = host.trim().lowercase().trimEnd('.')
        require(name.isNotEmpty()) { "Expected a host name" }
        return if (allow) {
            HostRules(site, allowed + name, denied - name)
        } else {
            HostRules(site, allowed - name, denied + name)
        }
    }
}

enum class HostAccess { Allowed, Denied, Unknown }
