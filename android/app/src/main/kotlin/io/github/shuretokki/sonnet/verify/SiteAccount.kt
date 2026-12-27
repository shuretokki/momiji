package io.github.shuretokki.sonnet.verify

import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl

/**
 * A person's sign-in at one plugin's site.
 */
internal class SiteAccount(
    /** WebView profile that keeps this plugin's sign-in separate. */
    val profile: String,
    private val site: HttpUrl,
    val readCookies: (HttpUrl) -> String?
) {
    /**
     * Check whether a request belongs to this sign-in's site.
     *
     * @param url Address to check against this account's site.
     * @return True for HTTPS on its registered domain or a subdomain.
     */
    fun owns(url: HttpUrl): Boolean {
        val base = site.topPrivateDomain() ?: return false
        return url.isHttps && url.topPrivateDomain() == base
    }
}

/**
 * Report whether this device can keep each sign-in apart.
 *
 * @param io Dispatcher on which to check device support.
 * @return True if WebView supports multiple profiles.
 */
internal suspend fun supportsAccounts(
    io: CoroutineDispatcher = Dispatchers.IO
) = withContext(io) { hasProfiles() }

private fun hasProfiles() =
    WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

/**
 * Open or create isolated WebView storage for a plugin sign-in.
 *
 * @param profile Name of a plugin's web view profile.
 * @param site Site whose hosts may receive this sign-in.
 * @return Account for reading site cookies, or null if this device
 *     cannot keep sign-ins apart.
 */
internal suspend fun openAccount(
    profile: String,
    site: HttpUrl
): SiteAccount? = withContext(Dispatchers.Main) {
    if (!hasProfiles()) return@withContext null
    val jar = ProfileStore.getInstance().getOrCreateProfile(profile)
        .cookieManager
    SiteAccount(profile, site) { jar.getCookie(it.toString()) }
}

/**
 * Clear cookies and web storage for one plugin's sign-in.
 *
 * Do nothing if this device lacks profile support or this profile
 * does not exist.
 *
 * @param profile Name of an existing WebView profile to clear.
 */
internal suspend fun forgetAccount(profile: String) =
    withContext(Dispatchers.Main) {
        if (!hasProfiles()) return@withContext
        val kept = ProfileStore.getInstance().getProfile(profile)
            ?: return@withContext
        kept.cookieManager.removeAllCookies(null)
        kept.cookieManager.flush()
        kept.webStorage.deleteAllData()
    }
