package io.github.shuretokki.sonnet.verify

import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl

/**
 * A person's sign-in at one plugin's site.
 *
 * @property profile Web view profile that keeps this sign-in apart from
 *   other plugins and from browser checks.
 */
internal class SiteAccount(
    val profile: String,
    private val site: HttpUrl,
    val readCookies: (HttpUrl) -> String?
) {
    fun owns(url: HttpUrl): Boolean {
        val base = site.topPrivateDomain() ?: return false
        return url.isHttps && url.topPrivateDomain() == base
    }
}

/** Report whether this device can keep each sign-in apart. */
internal suspend fun supportsAccounts(
    io: CoroutineDispatcher = Dispatchers.IO
) = withContext(io) { hasProfiles() }

private fun hasProfiles() =
    WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

/**
 * Open what a person signed in to.
 *
 * @param profile Name of a plugin's web view profile.
 * @param site Site whose hosts may receive this sign-in.
 * @return Null when this device cannot keep sign-ins apart.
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

/** Erase everything that one plugin's sign-in left on this device. */
internal suspend fun forgetAccount(profile: String) =
    withContext(Dispatchers.Main) {
        if (!hasProfiles()) return@withContext
        val kept = ProfileStore.getInstance().getProfile(profile)
            ?: return@withContext
        kept.cookieManager.removeAllCookies(null)
        kept.cookieManager.flush()
        kept.webStorage.deleteAllData()
    }
