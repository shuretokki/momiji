package io.github.shuretokki.momiji.verify

import android.webkit.CookieManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SiteAccountTest {
    private val site = "https://example.com/account/page".toHttpUrl()

    @Test
    fun forgetAccount_erasesOnePluginOnly() = runBlocking {
        assumeTrue(supportsAccounts())
        val one = checkNotNull(openAccount("test one", site))
        val two = checkNotNull(openAccount("test two", site))
        signIn("test one", "key=one; Path=/account")
        signIn("test two", "key=two; Path=/account")
        assertEquals("key=one", one.readCookies(site))
        assertEquals("key=two", two.readCookies(site))
        val shared = CookieManager.getInstance()
        assertNull(shared.getCookie(site.toString()))
        forgetAccount("test one")
        assertNull(one.readCookies(site))
        assertEquals("key=two", two.readCookies(site))
        forgetAccount("test two")
    }

    private suspend fun signIn(profile: String, cookie: String) =
        withContext(Dispatchers.Main) {
            check(
                WebViewFeature.isFeatureSupported(
                    WebViewFeature.MULTI_PROFILE
                )
            )
            ProfileStore.getInstance().getOrCreateProfile(profile)
                .cookieManager.setCookie(site.toString(), cookie)
        }
}
