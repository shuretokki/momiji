package io.github.shuretokki.momiji.plugin

import io.github.shuretokki.momiji.verify.verificationDestination
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HostRulesTest {
    @Test
    fun verificationDestination_requiresHttpsAndAllowedDomain() {
        val site = "https://www.example.co.uk".toHttpUrl()
        val hosts =
            listOf("img.example.co.uk", "challenges.cloudflare.com")
        for (host in hosts) {
            val url = site.verificationDestination("https://$host")
            assertEquals(host, url?.host)
        }
        assertNull(
            site.verificationDestination("http://www.example.co.uk")
        )
        assertNull(site.verificationDestination("https://other.co.uk"))
        assertNull(site.verificationDestination("https://127.0.0.1"))
        assertNull(site.verificationDestination("https://localhost"))
    }

    @Test
    fun verificationDestination_opensOtherSitesOnlyToSignIn() {
        val site = "https://www.example.co.uk".toHttpUrl()
        val other = "https://accounts.example.org/start"
        assertNull(site.verificationDestination(other))
        val url = site.verificationDestination(other, signingIn = true)
        assertEquals("accounts.example.org", url?.host)
        val bad = listOf("http://example.org", "https://127.0.0.1")
        for (address in bad) {
            assertNull(
                site.verificationDestination(address, signingIn = true)
            )
        }
    }

    @Test
    fun check_registrableDomains() {
        val rules = HostRules(
            PluginSite("https://www.example.co.uk"),
            allowed = setOf("example.org", "127.0.0.1", "[::1]"),
            denied = setOf("example.net")
        )
        val cases = mapOf(
            "img.example.co.uk" to HostAccess.Allowed,
            "cdn.example.org" to HostAccess.Allowed,
            "img.example.net" to HostAccess.Denied,
            "other.co.uk" to HostAccess.Unknown,
            "lookalike-example.co.uk" to HostAccess.Unknown,
            "example.co.uk.example.net" to HostAccess.Denied,
            "127.0.0.1" to HostAccess.Denied,
            "[::1]" to HostAccess.Denied
        )
        for ((host, state) in cases) {
            assertEquals(
                host,
                state,
                rules.check("https://$host".toHttpUrl())
            )
        }
    }

    @Test
    fun image_resolvesAndCollectsUnknownDomains() {
        val site = PluginSite("https://example.com/books/")
        val hosts = CallHosts(HostRules(site))
        assertEquals(
            "https://example.com/books/cover.png",
            hosts.image("cover.png")
        )
        assertNull(hosts.image("https://127.0.0.1/1.png"))
        assertNull(hosts.image("data:image/png,ignored"))
        hosts.requireApproval()
        assertNull(hosts.image("//img.example.co.uk/1.png"))
        assertNull(hosts.image("//cdn.example.co.uk/2.png"))
        val err = assertThrows(HostApprovalNeeded::class.java) {
            hosts.requireApproval()
        }
        assertEquals(setOf("example.co.uk"), err.hosts)
    }

    @Test
    fun answered_keepsSignIn() {
        val site = PluginSite("https://example.com")
        val rules = HostRules(site, signedIn = true)
        assertTrue(rules.answered("example.org", true).signedIn)
        assertTrue(rules.answered("example.org", false).signedIn)
    }
}
