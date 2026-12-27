package io.github.shuretokki.sonnet.runtime

import android.content.Context
import android.os.Build
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.core.content.edit

/**
 * Read the browser name that WebView sends to sites.
 *
 * Call it off the main thread. Android starts WebView to answer. A
 * stored answer avoids that until Android or WebView updates.
 *
 * @return User agent text of this phone's WebView.
 */
internal fun Context.browserName(): String {
    val web = WebView.getCurrentWebViewPackage()?.versionName
    val key = "$web ${Build.FINGERPRINT}"
    val store = getSharedPreferences("browser", Context.MODE_PRIVATE)
    return store.getString(key, null)
        ?: WebSettings.getDefaultUserAgent(this).also {
            store.edit {
                val _ = clear().putString(key, it)
            }
        }
}
