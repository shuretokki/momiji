package io.github.shuretokki.sonnet.plugin

import io.github.shuretokki.sonnet.verify.isIpLiteral
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * What one plugin may reach.
 *
 * @property signedIn Whether requests to its own site carry cookies
 *   from a sign-in page. A plugin itself cannot read them.
 */
@Serializable
data class HostRules(
    val site: PluginSite,
    val allowed: Set<String> = emptySet(),
    val denied: Set<String> = emptySet(),
    val signedIn: Boolean = false
) {
    fun check(url: HttpUrl): HostAccess {
        val base = url.takeUnless { it.isIpLiteral() }
            ?.topPrivateDomain()
        return when {
            base == null || base in denied -> HostAccess.Denied

            base in allowed ||
                base == site.text.toHttpUrlOrNull()
                    ?.topPrivateDomain() ->
                HostAccess.Allowed

            else -> HostAccess.Unknown
        }
    }

    /** Remember a person's answer about one site. */
    fun answered(host: String, allow: Boolean): HostRules {
        val name = host.trim().lowercase().trimEnd('.')
        require(name.isNotEmpty()) { "Expected a host name" }
        return if (allow) {
            copy(allowed = allowed + name, denied = denied - name)
        } else {
            copy(allowed = allowed - name, denied = denied + name)
        }
    }
}

enum class HostAccess { Allowed, Denied, Unknown }
