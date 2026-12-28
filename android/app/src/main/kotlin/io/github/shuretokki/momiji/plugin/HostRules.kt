package io.github.shuretokki.momiji.plugin

import io.github.shuretokki.momiji.verify.isIpLiteral
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Describe where one plugin may send requests.
 *
 * @property site Plugin site whose base domain is allowed by default.
 * @property allowed Base domains a person has approved.
 * @property denied Base domains a person has blocked.
 * @property signedIn Whether requests to its own site carry cookies
 *     from a sign-in page. A plugin cannot read these cookies.
 */
@Serializable
data class HostRules(
    val site: PluginSite,
    val allowed: Set<String> = emptySet(),
    val denied: Set<String> = emptySet(),
    val signedIn: Boolean = false
) {
    /**
     * Decide host access by registrable domain.
     *
     * A denial takes priority over approval or this plugin's own site.
     *
     * @param url Request address whose domain to check.
     * @return Allowed, denied, or unknown if a decision is needed.
     *     Denies IP literals and hosts without a registrable domain.
     */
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

    /**
     * Remember a person's answer about one site.
     *
     * @param host Base domain to trim, lowercase and remove final dots.
     * @param allow Whether to approve or deny access to this host.
     * @return New rules with a replacement decision for this host.
     */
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
